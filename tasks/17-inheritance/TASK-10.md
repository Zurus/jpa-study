# Задание 10. Сравнение стратегий по стоимости persist

- Тема: Наследование сущностей (Entity Inheritance)
- Difficulty: 10/10
- Что нужно сделать:
Добавить метод в `com.example.jpalab.service.ProductHierarchyService`:

Метод по очереди persist-ит (с flush) по одной новой сущности
из каждой иерархии — `DigitalProduct` (SINGLE_TABLE), `Car`
(JOINED), `PdfDocument` (TABLE_PER_CLASS) — и замеряет число
prepared statement через Hibernate `Statistics`.

Возвращаемый мапа:

- `"singleTable"` → число prepared statement при persist цифрового товара;
- `"joined"` → то же для `Car`;
- `"tablePerClass"` → то же для `PdfDocument`.
- Стартовый код:
```java
public Map<String, Integer> persistStatementCounts() {
    // TODO
}
```
- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t17.TASK10Test#persistStatementCountsPerStrategy
```

- Критерий приёмки:

- `singleTable = 1` (один INSERT в общую таблицу);
- `joined = 2` (INSERT в корень + INSERT в подкласс);
- `tablePerClass = 2` (next value последовательности + INSERT).

- Подсказка (не решение):

`Statistics` доступен через
`entityManager.unwrap(Session.class).getSessionFactory().getStatistics()`;
перед каждым замером сбрасывайте счётчики (`statistics.clear()`).
`TABLE_PER_CLASS` с `SEQUENCE` добавляет один prepared statement
на получение значения последовательности — учтите это в замере.
