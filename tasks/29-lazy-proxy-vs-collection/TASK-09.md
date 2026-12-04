# Задание 09. Использование LAZY-коллекции вне транзакции: LazyInitializationException

- Тема: LAZY proxy vs LAZY collection
- Difficulty: 9/10
- Что нужно сделать:
  1. Добавьте в сервис `LazyLoadingService` метод
     `collectionUseAfterTransaction`.
  2. Реализуйте: в одной транзакции (`TransactionTemplate`)
     загрузите категорию `em.find(Category.class, categoryId)` — не
     касаясь коллекции; commit (сущность detached, сессия закрыта).
     Затем, ВНЕ транзакции, в том же методе:
     - попытайтесь выполнить `category.getProducts().size()`,
       перехватите исключение и запомните его simple name (если
       исключений не было — `"NO_EXCEPTION"`);
     - отдельно попытайтесь выполнить обращение к ПОЛЮ
       `category.getProducts()`, запомните simple name исключения
       (или `null`, если исключений нет);
     - запишите состояние коллекции `wasInitialized()` после
       транзакции
       (`((org.hibernate.collection.spi.PersistentCollection) col)
       .wasInitialized()`).
     Возвращайте `Object[] {исключениеИспользования,
     исключениеПоля, wasInitializedПослеТранзакции}`.
  Тест создаёт категорию с двумя товарами, перехватывает SQL вокруг
  вызова и проверяет: `size()` на неинициализированной
  detached-коллекции — `LazyInitializationException` (отложенный
  SELECT строк коллекции выполнить негде); обращение к полю
  `getProducts()` исключений НЕ бросает — возвращается та же
  обёртка; `wasInitialized()` после транзакции остаётся false
  (неудачная попытка использования коллекцию не «загружает»); в
  перехваченном SQL ровно один SELECT по таблице `categories`
  (загрузка) и ни одного SELECT по таблице `products` — LIE-доступ
  SQL не выполнял; число товаров категории в БД не изменилось
  (native-SELECT).
- Стартовый код:

```java
// LazyLoadingService.java (метод добавляется к заданию 08)
    /**
     * Тема 29, задание 09: tx — em.find(categoryId) (к коллекции
     * не обращаться); ПОСЛЕ commit, вне транзакции:
     * c.getProducts().size() — перехватить исключение (simple name
     * или "NO_EXCEPTION"); отдельно c.getProducts() — записать
     * исключение (simple name или null); записать
     * wasInitialized() после транзакции. Вернуть
     * {исключениеИспользования, исключениеПоля,
     *  wasInitializedПослеТранзакции}.
     */
    public Object[] collectionUseAfterTransaction(Long categoryId) {
        // TODO: тема 29, задание 09
        throw new UnsupportedOperationException("TASK-09");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t29.TASK09Test#collectionUseAfterTransactionThrowsLazyInitializationException
```

- Критерий приёмки:
  - тест зелёный;
  - `size()` коллекции вне транзакции —
    `LazyInitializationException`;
  - обращение к полю `getProducts()` исключений не даёт,
    `wasInitialized()` == false;
  - в перехваченном SQL нет ни одного SELECT по таблице `products`;
  - БД не изменилась.
- Подсказка (не решение):
  у коллекции та же судьба, что у прокси, но «порог» исключения
  ниже: у прокси без сессии ещё работает `getId()`, у коллекции же
  БЕЗОПАСНО только получение самой обёртки — любое использование
  (начиная с `size()`) требует сессии.
