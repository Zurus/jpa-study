# Кейс 46. Read model с LAZY-полем

- Тема: Fetch-стратегии: LAZY-поле за пределами сессии (тема 10)
- Difficulty: 6/10
- Сценарий: внешний потребитель получает «фотографии» товаров —
  плоские read model (`ProductReadModel`). Категория у товара —
  ленивое (LAZY) поле: прочитать его можно только в рамках
  открытой сессии. Контракт: read model строится внутри
  транзакции; за её пределами обращение к LAZY-прокси даёт
  `LazyInitializationException`. Сейчас сущности загружаются
  одним (мгновенно завершающимся) транзакционным вызовом, а
  «фотография» снимается уже после его завершения.
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/service/ScenarioCatalogReadModelService.java`)
  и исправь его, чтобы read model собиралась, не падая на
  LAZY-поле. Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/example/jpalab/service/ScenarioCatalogReadModelService.java`):

```java
@Transactional(readOnly = true)
List<Product> loadProducts(String namePrefix) {
    return repository.findByNameStartingWith(namePrefix);
}

public List<ProductReadModel> readModelsFor(String namePrefix) {
    // Транзакция loadProducts здесь уже завершена.
    List<Product> products = loadProducts(namePrefix);

    List<ProductReadModel> models = new ArrayList<>();
    for (Product product : products) {
        models.add(toModel(product));
    }
    return models;
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE46Test#readModelIsBuiltWithoutLazyException
```

- Критерий приёмки:
  - тест зелёный;
  - `readModelsFor` возвращает read model для каждого товара
    (у одного — имя категории, у другого — `null`);
  - исключений нет: LAZY-поле прочитано внутри открытой сессии.
- Подсказка (не решение): граница транзакции сейчас проходит
  в НЕПРАВОМ месте: загрузка и чтение полей должны находиться
  ПО ЭТУ сторону границы, а не по разные.
