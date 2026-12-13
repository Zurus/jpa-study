# Кейс 25. Flush перед запросом

- Тема: Flush и ActionQueue (тема 25)
- Difficulty: 5/10
- Сценарий: `ScenarioStockCountService.countMovesForSymbol` добавляет
  движение по складу (`StockMove`, SEQUENCE-идентификатор — INSERT
  откладывается до flush) и сразу считает число движений по этому
  символу. Результат должен УЧИТЫВАТЬ только что добавленное
  движение. Здесь выключен автоматический flush
  (`FlushModeType.COMMIT`: flush только в момент commit), но перед
  подсчётом flush явно не вызывается — SELECT читает таблицу до записи
  INSERT и считает на одну строку меньше.
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/service/ScenarioStockCountService.java`)
  и исправь его, чтобы запрос считал новое движение (flush перед
  запросом). Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/example/jpalab/service/ScenarioStockCountService.java`):

```java
@Transactional
public long countMovesForSymbol(String symbol, int newDelta) {
    StockMove move = StockMove.of(symbol, newDelta);

    em.setFlushMode(FlushModeType.COMMIT);
    moveRepository.save(move); // INSERT отложен: flush — только в момент commit

    // Подсчёт движений по символу: должен учитывать только что добавленное.
    Long count = ((Number) em.createNativeQuery(
                    "select count(*) from stock_moves where symbol = :symbol")
            .setParameter("symbol", symbol)
            .getSingleResult()).longValue();
    return count;
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE25Test#countIncludesJustAddedMove
```

- Критерий приёмки:
  - тест зелёный;
  - подсчёт вернул 3 (2 существующих + 1 только что добавленное
    движение).
- Подсказка (не решение): SELECT видит только то, что уже записано в
  БД — приведи отложенный INSERT в исполнение до выполнения запроса
  в той же транзакции.
