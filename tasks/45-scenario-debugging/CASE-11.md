# Кейс 11. @Query с native query

- Тема: Native queries (тема 03)
- Difficulty: 1/10
- Сценарий: складской отчёт
  `ScenarioNativeReportRepository.findAboveStock` читает строки
  напрямую из БД (native SQL — BI смотрит в ту же таблицу
  `products`). Отчёт не выполняется вообще: native-запрос падает на
  уровне БД, а вместе с ним падает и всё, что отчёт вызывает.
- Что нужно сделать: найди баг в
  `src/main/java/com/example/jpalab/repository/ScenarioNativeReportRepository.java`
  и исправь его, чтобы отчёт возвращал товары с остатком больше
  заданного. Тест менять нельзя.
- Стартовый код (дефектное состояние):

```java
@Query(value = "select * from products where stockQuantity > :minStock order by id",
       nativeQuery = true)
List<Product> findAboveStock(@Param("minStock") int minStock);
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE11Test#nativeReportFindsProductsAboveStock
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт возвращает только товар с остатком больше 6;
  - запрос остаётся native (читает реальные имена колонок БД).
- Подсказка (не решение): в native SQL работают имена колонок таблицы
  (см. DDL/H2), а не имена полей Java-класса — проверь, какое имя
  колонки на самом деле существует в таблице `products`.
