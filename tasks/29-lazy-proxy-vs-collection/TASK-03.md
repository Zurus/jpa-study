# Задание 03. getReference(): SELECT не раньше первого доступа к свойству

- Тема: LAZY proxy vs LAZY collection
- Difficulty: 3/10
- Что нужно сделать:
  1. Добавьте в сервис `LazyLoadingService` метод
     `getReferenceDefersSelect`.
  2. Реализуйте: в одной транзакции (`TransactionTemplate`)
     получите прокси `Object proxy =
     em.getReference(Product.class, productId)`; запишите,
     НЕИНИЦИАЛИЗИРОВАН ли прокси сразу после `getReference()`
     (проверка — `proxy instanceof HibernateProxy hp &&
     hp.getHibernateLazyInitializer().isUninitialized()`); затем
     выполните первое использование —
     `((Product) proxy).getName()`; commit. Возвращайте
     `Object[] {неинициализированПослеGetReference, имя}`.
  Тест создаёт товар, перехватывает SQL вокруг вызова и проверяет:
  общее число SELECT по таблице `products` — ровно ОДИН (и ни
  одного по `categories`): если бы `getReference()` сам выполнил
  SELECT, их было бы два (один за «загрузку» + один за инициализацию
  при чтении имени); флаг «неинициализирован после
  getReference» == true; имя совпадает с именем из БД.
- Стартовый код:

```java
// LazyLoadingService.java (метод добавляется к заданию 02)
    /**
     * Тема 29, задание 03: одна транзакция —
     * Object proxy = em.getReference(Product.class, productId);
     * записать, неинициализирован ли прокси сразу после
     * getReference(); затем первое использование:
     * ((Product) proxy).getName(); commit; вернуть
     * {неинициализированПослеGetReference, имя}.
     */
    public Object[] getReferenceDefersSelect(Long productId) {
        // TODO: тема 29, задание 03
        throw new UnsupportedOperationException("TASK-03");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t29.TASK03Test#getReferenceExecutesNoSelectBeforeFirstAccess
```

- Критерий приёмки:
  - тест зелёный;
  - в перехваченном SQL ровно один SELECT по таблице `products`
    (его выполняет инициализация при чтении имени, а не
    `getReference()`);
  - сразу после `getReference()` прокси неинициализирован;
  - имя товара совпадает с БД.
- Подсказка (не решение):
  `getReference()` — «прокси по идентификатору»: Hibernate
  гарантирует наличие сущности в контексте, но строку не читает;
  момент чтения — первое обращение к свойству, и его SELECT
  отличим от `getReference()` числом выражений.
