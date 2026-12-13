# Кейс 07. @Query с неправильным JPQL

- Тема: JPQL @Query (тема 02)
- Difficulty: 7/10
- Сценарий: реестр-отчёт «товары категории + товары без категории»:
  осиротевшие товары (без категории) должны остаться на контроле.
  Метод `ScenarioCategoryReportRepository.findInCategoryOrOrphaned`
  возвращает неверное множество — товары без категории из результата
  выпадают, хотя `or p.category is null` в запросе есть. Запрос
  компилируется и выполняется: баг — в семантике JPQL, не в синтаксисе.
- Что нужно сделать: найди баг в JPQL
  (`src/main/java/com/example/jpalab/repository/ScenarioCategoryReportRepository.java`)
  и исправь его, чтобы в отчёт попадали и товары категории, и товары без
  категории. Тест менять нельзя.
- Стартовый код (дефектное состояние, `src/main/java/com/example/jpalab/repository/ScenarioCategoryReportRepository.java`):

```java
public interface ScenarioCategoryReportRepository extends JpaRepository<Product, Long> {

    @Query("select p from Product p where p.category.name = :categoryName or p.category is null")
    List<Product> findInCategoryOrOrphaned(@Param("categoryName") String categoryName);
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE07Test#reportContainsOrphanedProductsToo
```

- Критерий приёмки:
  - тест зелёный;
  - при 3 товарах категории `T45-07-ALPHA` и 2 товарах без категории
    отчёт возвращает 5 строк;
  - обе осиротевшие строки присутствуют в результате.
- Подсказка (не решение): неявный join через `p.category.name` — это
  INNER JOIN; посмотри, что он делает со строками, у которых категории
  нет, до применения WHERE.
