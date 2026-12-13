# Кейс 08. Pageable без сортировки

- Тема: Пагинация (Page / Slice / Pageable / Sort) (тема 08)
- Difficulty: 8/10
- Сценарий: каталог листают постранично. Бизнес-правило: страницы
  упорядочены по цене по возрастанию, при равных ценах — по имени по
  возрастанию (стабильный порядок при перелистывании). Фактически
  `ScenarioCatalogService.pageByPrice` отдаёт страницы без порядка,
  заданного правилом: при перелистывании товары «прыгают», у
  равных цен порядок произвольный.
- Что нужно сделать: найди баг в
  `src/main/java/com/example/jpalab/service/ScenarioCatalogService.java`
  и исправь его, чтобы страницы каталога шли в порядке бизнес-правила
  (цена по возрастанию, тай-брейк — имя по возрастанию). Тест менять
  нельзя.
- Стартовый код (дефектное состояние, `src/main/java/com/example/jpalab/service/ScenarioCatalogService.java`):

```java
@Service("scenarioCatalogService")
public class ScenarioCatalogService {

    private final ProductRepository productRepository;

    /** Страница всего каталога в порядке, заданном бизнес-правилом выше. */
    public Page<Product> pageByPrice(long page, int size) {
        return productRepository.findAll(PageRequest.of((int) page, (int) size));
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE08Test#catalogPagesAreOrderedByPriceThenName
```

- Критерий приёмки:
  - тест зелёный;
  - при 4 товарах (цены 300/100/200/200, вставлены в «перемешанном»
    порядке) `pageByPrice(0, 2)` = [`T45-08-B`(100), `T45-08-A`(200)],
    `pageByPrice(1, 2)` = [`T45-08-D`(200), `T45-08-C`(300)];
  - `totalElements` = 4.
- Подсказка (не решение): `Pageable` умеет носить порядок — передай
  его в `PageRequest` и совпади его с бизнес-правилом (включая
  тай-брейк).
