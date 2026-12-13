# Кейс 26. saveAll без батчинга: flush в цикле

- Тема: JDBC batching и saveAll() (тема 26)
- Difficulty: 6/10
- Сценарий: `ScenarioStockLoadService.loadStockMoves` грузит в БД 30
  движений `StockMove` (SEQUENCE-идентификатор — INSERT можно
  откладывать и объединять в JDBC-батчи). В контексте кейса включён
  `hibernate.jdbc.batch_size=10`. Сейчас в цикле после каждой записи
  вызывается явный `em.flush()` — каждый INSERT выполняется отдельным
  SQL-выражением, и батч никогда не набирается: 30 выражений вместо 1.
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/service/ScenarioStockLoadService.java`)
  и исправь его, чтобы все вставки одного окна ушли с батчингом,
  сохранив число записанных строк. Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/example/jpalab/service/ScenarioStockLoadService.java`):

```java
@Transactional
public int loadStockMoves(String symbol, int n) {
    for (int i = 0; i < n; i++) {
        moveRepository.save(StockMove.of(symbol, i));
        em.flush(); // каждый INSERT уходит в БД отдельным SQL-выражением
    }
    return n;
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE26Test#bulkLoadGoesThroughOneBatch
```

- Критерий приёмки:
  - тест зелёный;
  - метод вернул 30, и в БД оказалось ровно 30 строк;
  - вставки одного окна ушли одним SQL-выражением (1), а не по одной
    на строку (30).
- Подсказка (не решение): батч набирается накопленными INSERT-ами к
  моменту flush — проверь, что в методе мешает батчу набраться.
