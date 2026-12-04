# Задание 08. Свойство LAZY-прокси вне транзакции: LazyInitializationException

- Тема: LAZY proxy vs LAZY collection
- Difficulty: 8/10
- Что нужно сделать:
  1. Добавьте в сервис `LazyLoadingService` метод
     `proxyPropertyAccessAfterTransaction`.
  2. Реализуйте: в одной транзакции (`TransactionTemplate`)
     загрузите товар `em.find(Product.class, productId)` — не
     касаясь категории; commit (после commit сущность detached,
     сессия закрыта). Затем, ВНЕ транзакции, в том же методе:
     - попытайтесь выполнить `product.getCategory().getName()`,
       перехватите исключение и запомните его simple name (если
       исключений не было — `"NO_EXCEPTION"`);
     - отдельно попытайтесь выполнить обращение к ПОЛЮ
       `product.getCategory()`, запомните simple name исключения
       (или `null`, если исключений нет);
     - запишите, остался ли прокси НЕИНИЦИАЛИЗИРОВАННЫМ
       (`ref instanceof HibernateProxy hp &&
       hp.getHibernateLazyInitializer().isUninitialized()`).
     Возвращайте `Object[] {исключениеСвойства,
     исключениеПоля, неинициализирован}`.
  Тест создаёт товар с категорией, перехватывает SQL вокруг вызова и
  проверяет: simple name исключения на доступ к свойству —
  `LazyInitializationException` (org.hibernate — отложенный SELECT
  выполнять негде: сессия закрыта); обращение к полю `getCategory()`
  исключений НЕ бросает (это просто доступ к полю — возвращается
  та же заглушка); прокси после неудачного доступа остаётся
  неинициализированным; в перехваченном SQL ровно один SELECT по
  таблице `products` (загрузка) и ни одного SELECT по таблице
  `categories` — LIE-доступ SQL не выполнял; имя категории в БД
  не изменилось (native-SELECT).
- Стартовый код:

```java
// LazyLoadingService.java (метод добавляется к заданию 07)
    /**
     * Тема 29, задание 08: tx — em.find(productId) (к категории
     * не обращаться); ПОСЛЕ commit, вне транзакции:
     * p.getCategory().getName() — перехватить исключение (simple
     * name или "NO_EXCEPTION"); отдельно p.getCategory() —
     * записать исключение (simple name или null); записать,
     * неинициализирован ли прокси. Вернуть
     * {исключениеСвойства, исключениеПоля, неинициализирован}.
     */
    public Object[] proxyPropertyAccessAfterTransaction(Long productId) {
        // TODO: тема 29, задание 08
        throw new UnsupportedOperationException("TASK-08");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t29.TASK08Test#proxyPropertyAccessAfterTransactionThrowsLazyInitializationException
```

- Критерий приёмки:
  - тест зелёный;
  - доступ к свойству прокси вне транзакции —
    `LazyInitializationException`;
  - обращение к полю `getCategory()` исключений не даёт, прокси
    остаётся неинициализированным;
  - в перехваченном SQL нет ни одного SELECT по таблице
    `categories`;
  - БД не изменилась.
- Подсказка (не решение):
  инициализация прокси — это SELECT, а SELECT может выполняться
  только в открытой сессии; поэтому «использование без сессии»
  деградирует из «отложенной загрузки» в исключение; при этом сам
  возврат прокси из геттера сущности — безобидное чтение поля.
