# Кейс 23. N+1 при выводе списка

- Тема: N+1: обнаружение и решения (тема 23)
- Difficulty: 3/10
- Сценарий: `ScenarioCategoryReportService.categoryProductCounts`
  выводит список «категория → число товаров». Сейчас для КАЖДОЙ
  категории отдельно читается её ленивая коллекция товаров: 1 SELECT
  по категориям + по 1 SELECT на категорию — классический N+1 при
  выводе списка.
- Что нужно сделать: найди причину N+1
  (`src/main/java/com/example/jpalab/service/ScenarioCategoryReportService.java`)
  и исправь её, чтобы отчёт собирался одним запросом, а число товаров
  для каждой категории осталось верным. Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/example/jpalab/service/ScenarioCategoryReportService.java`):

```java
@Transactional(readOnly = true)
public Map<String, Long> categoryProductCounts() {
    Map<String, Long> result = new LinkedHashMap<>();
    for (Category category : categoryRepository.findAll()) {
        // Ленивая коллекция: на каждую категорию — отдельный SELECT товаров.
        result.put(category.getName(), (long) category.getProducts().size());
    }
    return result;
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE23Test#categoryReportIsBuiltWithSingleQuery
```

- Критерий приёмки:
  - тест зелёный;
  - в отчёте у каждой из трёх категорий по 2 товара;
  - отдельных SELECT-ов товаров «на каждую категорию» нет — отчёт
    собирается одним запросом.
- Подсказка (не решение): если нужна только ЧИСЛЕННОСТЬ, коллекцию
  грузить не обязательно — считай её в самом запросе (GROUP BY).
