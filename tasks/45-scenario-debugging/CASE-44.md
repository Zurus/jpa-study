# Кейс 44. Batch update с частичным сбоем

- Тема: Batch update: атомарность пакета (тема 44)
- Difficulty: 4/10
- Сценарий: прайс-лист приходит пакетом строк `(name, price)`,
  и пакет обязан применяться как единое целое: либо все строки
  применены, либо ни одной. В пакете есть «плохая» строка — на
  несуществующий товар. Сейчас сбой плохой строки проглатывается
  внутри цикла, и остальные строки пакета коммитятся без неё —
  частичное применение.
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/service/ScenarioProductBatchUpdateService.java`)
  и исправь его, чтобы сбой одной строки откатывал весь пакет.
  Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/example/jpalab/service/ScenarioProductBatchUpdateService.java`):

```java
@Transactional
public int applyPrices(List<PriceRow> rows) {
    int updated = 0;
    for (PriceRow row : rows) {
        try {
            Product product = repository.findByName(row.name())
                    .orElseThrow(() -> new IllegalArgumentException("нет товара: " + row.name()));
            product.setPrice(row.price());
            repository.save(product);
            em.flush();
            updated++;
        } catch (Exception e) {
            // «Пропустим плохую строку и продолжим пакет».
            // Баг: сбой одной строки не откатывает весь пакет.
        }
    }
    return updated;
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE44Test#badRowRollsBackWholeBatch
```

- Критерий приёмки:
  - тест зелёный;
  - `applyPrices` бросает `IllegalArgumentException` (сбой не
    проглатывается);
  - цены обеих «хороших» строк пакета НЕ изменились (native-SELECT)
    — применённые до сбоя строки откатились вместе с пакетом.
- Подсказка (не решение): `@Transactional` откатывает транзакцию
  только если исключение ВЫХОДИТ наружу — посмотри, что мешает
  исключению плохой строки покинуть метод.
