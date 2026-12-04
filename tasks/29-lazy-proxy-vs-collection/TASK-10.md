# Задание 10. Ловушка: прокси и LAZY-коллекция после окончания транзакции

- Тема: LAZY proxy vs LAZY collection
- Difficulty: 10/10
- Что нужно сделать:
  1. Добавьте в сервис `LazyLoadingService` метод
     `lazyBehaviorTrapComparison`.
  2. Реализуйте: в одной транзакции (`TransactionTemplate`)
     загрузите товар `em.find(Product.class, productId)` (у товара
     есть категория) и категорию `em.find(Category.class,
     categoryId)` (к коллекции не обращаться); commit — обе
     сущности detached, их LAZY-связи НЕИНИЦИАЛИЗОВАННЫ. Затем,
     ВНЕ транзакции, в том же методе, выполните «ловушные»
     обращения и соберите результаты в `Map<String, Object>`
     (ключи — простые строки):
     - `"proxyId"` — значение `product.getCategory().getId()`
       (Long), если же будет брошено исключение — его simple name
       (String);
     - `"proxyNameException"` — simple name исключения от
       `product.getCategory().getName()` (String), либо `null`,
       если исключений не было;
     - `"proxyFieldAccessException"` — simple name исключения от
       `product.getCategory()` (String), либо `null`;
     - `"collectionSizeException"` — simple name исключения от
       `category.getProducts().size()` (String), либо `null`;
     - `"collectionFieldAccessException"` — simple name исключения
       от `category.getProducts()` (String), либо `null`.
     Возвращайте карту.
  Тест создаёт категорию с одним товаром, перехватывает SQL вокруг
  вызова и проверяет всю картину: `proxyId` — значение id категории
  (Long, совпадает с id из БД) — `getId()` вне транзакции работает;
  `proxyNameException` — `null`: строка категории была загружена
  в ТУЮ ЖЕ сессию, и прокси сопоставлен с загруженной инстанцией —
  доступ к имени категории через товар вне транзакции РАБОТАЕТ, без
  SQL и без исключений (в отличие от задания 08, где цель не
  загружалась и свойство давало LIE);
  `proxyFieldAccessException` — `null`: геттер поля безопасен;
  `collectionSizeException` — `LazyInitializationException`: у
  коллекции такого «спасения» нет — она ни разу не использовалась,
  и загрузка родителя её не инициализирует;
  `collectionFieldAccessException` — `null`: получение обёртки
  коллекции безопасно; в перехваченном SQL ровно один SELECT по
  таблице `products` и ровно один SELECT по таблице `categories`
  (загрузки) — НИ ОДНО из «ловушных» обращений SELECT не выполнило;
  состояние БД (имя категории, число её товаров) не изменилось
  (native-SELECT).
- Стартовый код:

```java
// LazyLoadingService.java (метод добавляется к заданию 09)
    /**
     * Тема 29, задание 10: tx — em.find(productId) и
     * em.find(categoryId) (к LAZY-связям не обращаться);
     * ПОСЛЕ commit, вне транзакции, выполнить «ловушные»
     * обращения и вернуть Map с ключами:
     *   "proxyId" — product.getCategory().getId() (Long) либо
     *      simple name бросившего исключения (String);
     *   "proxyNameException" — simple name исключения от
     *      product.getCategory().getName() либо null;
     *   "proxyFieldAccessException" — simple name исключения от
     *      product.getCategory() либо null;
     *   "collectionSizeException" — simple name исключения от
     *      category.getProducts().size() либо null;
     *   "collectionFieldAccessException" — simple name исключения
     *      от category.getProducts() либо null.
     */
    public Map<String, Object> lazyBehaviorTrapComparison(Long productId,
                                                          Long categoryId) {
        // TODO: тема 29, задание 10
        throw new UnsupportedOperationException("TASK-10");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t29.TASK10Test#detachedProxyIdWorksButPropertyAndCollectionUseThrow
```

- Критерий приёмки:
  - тест зелёный;
  - `proxyId` — id категории из БД (Long);
  - `proxyNameException` — `null` (цель была в сессии — прокси
    сопоставлен с загруженной инстанцией, имя читается без
    исключений);
  - `collectionSizeException` —
    `LazyInitializationException`;
  - `proxyFieldAccessException` и `collectionFieldAccessException`
    — `null`;
  - в перехваченном SQL ровно 2 SELECT (по одному за каждую
    загрузку), «ловушные» обращения SQL не выполнили;
  - БД не изменилась.
- Подсказка (не решение):
  различие двух LAZY-механизмов становится видно только при
  сравнении: ленивое состояние ССЫЛКИ стирается, если целевая
  строка загружена в ту же сессию (прокси сопоставляется с
  инстансом — и доступ к свойствам после транзакции работает);
  ленивое состояние КОЛЛЕКЦИИ стирается только использованием
  самой коллекции — загрузка родителя её не инициализирует, и
  `size()` после закрытия сессии всё равно LIE. Это и есть
  ловушка: «я же загрузил категорию» спасает прокси, но не
  спасает её коллекцию.
