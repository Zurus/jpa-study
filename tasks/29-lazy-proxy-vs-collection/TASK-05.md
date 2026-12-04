# Задание 05. Загрузка Category: LAZY-коллекция не загружается

- Тема: LAZY proxy vs LAZY collection
- Difficulty: 5/10
- Что нужно сделать:
  1. Добавьте в сервис `LazyLoadingService` метод
     `loadCategoryWithLazyProducts`.
  2. Реализуйте: в одной транзакции (`TransactionTemplate`)
     загрузите категорию `em.find(Category.class, categoryId)` — и
     НИЧЕГО не делайте с коллекцией `products` (ни `size()`, ни
     итерации, ни чтения полей товаров); commit. Возвращайте
     сущность.
  Тест создаёт категорию с двумя товарами, перехватывает SQL вокруг
  вызова и проверяет: ровно ОДИН SELECT по таблице `categories`
  (общее число выражений — 1), ни одного SELECT по таблице
  `products` — `@OneToMany` с fetch = LAZY загружает не строки
  коллекции, а её НЕИНИЦИАЛИЗОВАННУЮ обёртку; у возвращённой
  категории `getProducts()` — `org.hibernate.collection.spi.
  PersistentCollection` с `wasInitialized()` == false.
  Важно: в тесте к коллекции НЕ обращаются (`size()` на
  неинициализированной detached-коллекции уже бросит исключение —
  см. задание 09).
- Стартовый код:

```java
// LazyLoadingService.java (метод добавляется к заданию 04)
    /**
     * Тема 29, задание 05: одна транзакция —
     * em.find(Category.class, categoryId); к коллекции products
     * НЕ обращаться; commit; вернуть сущность.
     */
    public Category loadCategoryWithLazyProducts(Long categoryId) {
        // TODO: тема 29, задание 05
        throw new UnsupportedOperationException("TASK-05");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t29.TASK05Test#loadingCategoryDoesNotLoadProductsCollection
```

- Критерий приёмки:
  - тест зелёный;
  - в перехваченном SQL ровно один SELECT по таблице `categories`
    и ни одного SELECT по таблице `products`;
  - `category.getProducts()` — неинициализированная
    `PersistentCollection`.
- Подсказка (не решение):
  LAZY-коллекция — «двойник» прокси для to-many: при загрузке
  родителя строки коллекции не читаются, а возвращается обёртка
  с флагом «ещё не загружено»; отличие от прокси в следующем —
  инициализация происходит при любом использовании, а не только
  при чтении свойств (задания 06–07).
