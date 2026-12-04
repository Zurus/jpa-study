# Задание 04. getId() у прокси: 0 SQL, без инициализации

- Тема: LAZY proxy vs LAZY collection
- Difficulty: 4/10
- Что нужно сделать:
  1. Добавьте в сервис `LazyLoadingService` метод
     `proxyGetIdWithoutInitialization`.
  2. Реализуйте: в одной транзакции (`TransactionTemplate`)
     получите прокси `Object proxy =
     em.getReference(Product.class, productId)`; вызовите
     `Long id = ((Product) proxy).getId()`; запишите, остался ли
     прокси НЕИНИЦИАЛИЗИРОВАННЫМ после `getId()`
     (`proxy instanceof HibernateProxy hp &&
     hp.getHibernateLazyInitializer().isUninitialized()`); commit.
     Других обращений к прокси в методе быть не должно. Возвращайте
     `Object[] {id, неинициализированПослеGetId}`.
  Тест создаёт товар, перехватывает SQL вокруг вызова и проверяет:
  общее число перехваченных выражений — НОЛЬ (не ни одного SELECT
  по `products` и `categories`): `getId()` у прокси выполняется без
  чтения строки; возвращённый id совпадает с id товара из БД; флаг
  «неинициализирован после getId» == true — `getId()` прокси НЕ
  инициализирует.
- Стартовый код:

```java
// LazyLoadingService.java (метод добавляется к заданию 03)
    /**
     * Тема 29, задание 04: одна транзакция —
     * Object proxy = em.getReference(Product.class, productId);
     * Long id = ((Product) proxy).getId(); записать, остался ли
     * прокси неинициализированным после getId(); commit; вернуть
     * {id, неинициализированПослеGetId}. Больше никаких
     * обращений к прокси.
     */
    public Object[] proxyGetIdWithoutInitialization(Long productId) {
        // TODO: тема 29, задание 04
        throw new UnsupportedOperationException("TASK-04");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t29.TASK04Test#getIdOnProxyDoesNotInitializeEntity
```

- Критерий приёмки:
  - тест зелёный;
  - в перехваченном SQL нет ни одного выражения (0 SELECT);
  - id совпадает с id товара;
  - прокси после `getId()` остаётся неинициализированным.
- Подсказка (не решение):
  прокси «знает» свой идентификатор ещё до инициализации — он
  передан заместителю при создании; поэтому `getId()` — единственный
  метод сущности, доступный неинициализированному прокси без SQL
  (вместе с `equals`/`hashCode`/`toString`).
