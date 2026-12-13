# Кейс 17. Fetch join с N+1

- Тема: @OneToMany: fetch join против N+1 (тема 23)
- Difficulty: 7/10
- Сценарий: отчёт «товар и его категория» по партии товаров
  `ScenarioFetchReportService.report`. Данные верны, но партия из 4
  товаров собирается 1 + N prepared statements (по LAZY-категории на
  строку); мониторинг требует, чтобы вся партия собиралась ОДНИМ
  запросом. Товар без категории обязан остаться в отчёте (null в
  имени категории) — не «исчезнуть» при сборе.
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/repository/ScenarioFetchReportRepository.java`
  и/или `src/main/java/com/example/jpalab/service/ScenarioFetchReportService.java`)
  и исправь его. Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/example/jpalab/repository/ScenarioFetchReportRepository.java`):

```java
public interface ScenarioFetchReportRepository extends JpaRepository<Product, Long> {

    List<Product> findBatchByNameStartingWith(String namePrefix);
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE17Test#reportLoadsWholeBatchWithSingleQuery
```

- Критерий приёмки:
  - тест зелёный;
  - в отчёте 4 строки, у товара без категории `categoryName` = null;
  - вся партия собрана ровно одним prepared statement (Hibernate
    Statistics в тесте).
- Подсказка (не решение): чтобы связность (LAZY-категория)
  загрузилась вместе с партией одним запросом, нужен join прямо в
  загрузке; вспомни, как объявляется «один запрос на всё» в
  `@Query` и почему к категории нужно относиться не как к inner join.
