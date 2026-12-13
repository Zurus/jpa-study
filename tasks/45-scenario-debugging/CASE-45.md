# Кейс 45. Пагинация с фильтром и неустойчивым порядком

- Тема: Постраничная выборка: фильтры и порядок (темы 07/08/35)
- Difficulty: 5/10
- Сценарий: отчёт «все товары с ценой не ниже минимальной»
  читается страницами по `PageRequest`. Три товара делят одну и
  ту же цену — ключ сортировки. Контракт: каждый товар попадает
  в экспорт ровно ОДИН раз, сколько бы товаров ни делили цену.
  Сейчас «дедупликация по ключу сортировки» выбрасывает из
  экспорта всех, кто делит цену с чужим товаром: из пяти
  подходящих товаров остаётся три.
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/service/ScenarioPriceReportService.java`)
  и исправь его, чтобы каждый подходящий товар попал в экспорт
  ровно один раз. Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/example/jpalab/service/ScenarioPriceReportService.java`):

```java
public List<Product> exportPricesAtLeast(BigDecimal minPrice, int pageSize) {
    List<Product> all = new ArrayList<>();
    int page = 0;
    while (true) {
        Page<Product> pageResult = repository.findByPriceGreaterThanEqual(
                minPrice, PageRequest.of(page, pageSize, Sort.by("price").ascending()));
        if (!pageResult.hasContent()) {
            break;
        }
        all.addAll(pageResult.getContent());
        if (!pageResult.hasNext()) {
            break;
        }
        page++;
    }

    // «Убираем дубликаты, которые появляются из-за неустойчивого
    // порядка сортировки»: товар, чья цена равна ключу сортировки
    // другой строки, считается дубликатом и выбрасывается.
    // Баг: цена — не идентификатор товара; по ключу сортировки
    // дедуплицировать экспорт нельзя.
    Map<BigDecimal, Product> byPrice = new LinkedHashMap<>();
    for (Product product : all) {
        byPrice.put(product.getPrice(), product);
    }
    return new ArrayList<>(byPrice.values());
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE45Test#exportIncludesEveryProductOnce
```

- Критерий приёмки:
  - тест зелёный;
  - в экспорте ровно пять подходящих товаров (native-данные:
    шесть создано, один дешевле фильтра), каждый один раз;
  - все три товара с ценой 15.00 присутствуют.
- Подсказка (не решение): дедупликация корректна только по
  идентификатору; «неустойчивый порядок» лечится не удалением
  строк, а стабильной сортировкой.
