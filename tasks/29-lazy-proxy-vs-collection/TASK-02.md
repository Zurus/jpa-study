# Задание 02. Первый доступ к LAZY-прокси: инициализация + SELECT

- Тема: LAZY proxy vs LAZY collection
- Difficulty: 2/10
- Что нужно сделать:
  1. Добавьте в сервис `LazyLoadingService` (создан в задании 01)
     метод `touchProxyAndGetCategory`.
  2. Реализуйте: в одной транзакции (`TransactionTemplate`)
     загрузите товар `em.find(Product.class, productId)`, затем
     выполните первое обращение к LAZY-связи —
     `product.getCategory().getName()` (результат можно
     проигнорировать); commit. Возвращайте сущность товара.
  Тест создаёт категорию с одним товаром, перехватывает SQL вокруг
  вызова и проверяет: ровно один SELECT по таблице `categories` —
  первый доступ к свойству прокси ИНИЦИАЛИЗИРУЕТ его: Hibernate
  выполняет отложенный SELECT строки категории; плюс один SELECT по
  таблице `products` (сама загрузка, общее число выражений — 2);
  у возвращённого товара `getCategory()` по-прежнему прокси, но уже
  ИНИЦИАЛИЗОВАННЫЙ (`getHibernateLazyInitializer().isUninitialized()`
  == false); чтение имени категории на возвращённой (detached, но
  инициализированной) сущности безопасно — значение совпадает с
  именем из БД.
- Стартовый код:

```java
// LazyLoadingService.java (метод добавляется к заданию 01)
    /**
     * Тема 29, задание 02: одна транзакция — em.find(productId),
     * первое обращение к прокси: p.getCategory().getName();
     * commit; вернуть сущность товара.
     */
    public Product touchProxyAndGetCategory(Long productId) {
        // TODO: тема 29, задание 02
        throw new UnsupportedOperationException("TASK-02");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t29.TASK02Test#firstProxyAccessInitializesWithSelect
```

- Критерий приёмки:
  - тест зелёный;
  - в перехваченном SQL ровно один SELECT по таблице `categories`
    (инициализация прокси) и один SELECT по таблице `products`;
  - прокси после обращения инициализирован;
  - имя категории читается без исключений и совпадает с БД.
- Подсказка (не решение):
  прокси инициализируется один раз — при первом обращении к
  СВОЙСТВУ целевой сущности (не при получении самого прокси);
  после инициализации данные живут в заместителе, и дальнейшие
  чтения не требуют сессии.
