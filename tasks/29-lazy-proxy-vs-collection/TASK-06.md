# Задание 06. Первое использование LAZY-коллекции: инициализация + SELECT

- Тема: LAZY proxy vs LAZY collection
- Difficulty: 6/10
- Что нужно сделать:
  1. Добавьте в сервис `LazyLoadingService` метод
     `touchProductsCollection`.
  2. Реализуйте: в одной транзакции (`TransactionTemplate`)
     загрузите категорию `em.find(Category.class, categoryId)`,
     затем выполните ПЕРВОЕ использование коллекции —
     `category.getProducts().size()` (результат можно
     проигнорировать); commit. Возвращайте сущность категории.
  Тест создаёт категорию с двумя товарами, перехватывает SQL вокруг
  вызова и проверяет: ровно один SELECT по таблице `products` —
  первое использование коллекции ИНИЦИАЛИЗИРУЕТ её: Hibernate
  выполняет отложенный SELECT строк коллекции; плюс один SELECT по
  таблице `categories` (загрузка родителя, общее число выражений —
  2); у возвращённой категории `getProducts()` —
  `PersistentCollection` с `wasInitialized()` == true; размер
  коллекции, прочитанный на возвращённой (detached, но
  инициализированной) сущности, равен 2 и читается без исключений.
- Стартовый код:

```java
// LazyLoadingService.java (метод добавляется к заданию 05)
    /**
     * Тема 29, задание 06: одна транзакция —
     * em.find(Category.class, categoryId), первое использование
     * коллекции: c.getProducts().size(); commit; вернуть
     * сущность категории.
     */
    public Category touchProductsCollection(Long categoryId) {
        // TODO: тема 29, задание 06
        throw new UnsupportedOperationException("TASK-06");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t29.TASK06Test#firstCollectionAccessInitializesWithSelect
```

- Критерий приёмки:
  - тест зелёный;
  - в перехваченном SQL ровно один SELECT по таблице `products`
    (инициализация коллекции) и один SELECT по таблице
    `categories`;
  - `wasInitialized()` коллекции == true;
  - размер коллекции равен числу товаров в БД.
- Подсказка (не решение):
  у коллекции нет «безопасного» доступа вроде `getId()` у прокси:
  любое использование (`size()`, итерация, `contains()`)
  инициализирует коллекцию — и это один SELECT, даже если строк в
  коллекции окажется ноль.
