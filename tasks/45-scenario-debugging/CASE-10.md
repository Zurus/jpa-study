# Кейс 10. Проекция с LAZY-полем

- Тема: Проекции (тема 10) + N+1 и стратегии загрузки (тема 07)
- Difficulty: 10/10
- Сценарий: плоский отчёт «товар и его категория» по партии товаров
  (`ScenarioProductReportRepository.findProductCategoryRows`), имена
  категорий собираются в `ScenarioProductReportService.
  categoryNamesOfProducts` сразу после возврата запроса, вне
  долгоживущей транзакции. Фактически отчёт не собирается: проекция
  несёт LAZY-связь `p.category`, которая после запроса недоступна —
  поля проекционных строк приходят null (строки отчёта теряются), и
  сервис падает при чтении категории. По контракту отчёт — плоский:
  ровно ОДИН SELECT на всю партию.
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/repository/ScenarioProductReportRepository.java`
  и/или `src/main/java/com/example/jpalab/service/ScenarioProductReportService.java`)
  и исправь его, чтобы отчёт собирался: 3 строки (у товара без
  категории — null в списке имён), ровно ОДИН SELECT на весь отчёт.
  Тест менять нельзя.
- Стартовый код (дефектное состояние, `src/main/java/com/example/jpalab/repository/ScenarioProductReportRepository.java`):

```java
public interface ScenarioProductReportRepository extends JpaRepository<Product, Long> {

    interface ProductCategoryRow {
        String getProductName();
        Category getCategory();
    }

    @Query("select p.name, p.category from Product p where p.name like :prefix order by p.id")
    List<ProductCategoryRow> findProductCategoryRows(@Param("prefix") String prefix);
}
```

и (`src/main/java/com/example/jpalab/service/ScenarioProductReportService.java`):

```java
public List<String> categoryNamesOfProducts(String prefix) {
    List<ScenarioProductReportRepository.ProductCategoryRow> rows =
            scenarioProductReportRepository.findProductCategoryRows(prefix);
    return rows.stream()
            .map(row -> row.getCategory().getName())
            .toList();
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE10Test#flatReportReadsCategoryNamesWithoutLazyAccess
```

- Критерий приёмки:
  - тест зелёный;
  - при 2 товарах категории `T45-10-ALPHA` и 1 товаре без категории
    список имён = [`T45-10-ALPHA`, `T45-10-ALPHA`, null];
  - на весь отчёт — ровно 1 prepared statement (Hibernate
    Statistics).
- Подсказка (не решение): в плоскую проекцию нести LAZY-ассоциацию
  нельзя — проецируй скалярное значение категории одним запросом
  (подумай, какой JOIN не выкинет товар без категории).
