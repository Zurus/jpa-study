# Задание 03. Изменение detached-инстанса + merge — один UPDATE

- Тема: Dirty checking и snapshot
- Difficulty: 3/10
- Что нужно сделать:
  Добавьте в `DirtyCheckingService` метод
  `BigDecimal mergeDetachedChange(Long productId, BigDecimal newPrice)`.
  Поведение: в транзакции 1 загрузите товар `em.find(Product.class,
  productId)` и завершите транзакцию (инстанс detached); измените у
  него `price` сеттером; в транзакции 2 выполните
  `em.merge(инстанс)` и commit. Возвращайте цену managed-инстанции,
  которую вернул `merge` (не исходного detached-объекта).
  Тест проверяет: ровно ОДИН UPDATE по `products` в перехваченном
  SQL, метод вернул `newPrice`, и цена в БД равна `newPrice`
  (native-SELECT).
- Стартовый код:

```java
// DirtyCheckingService.java (метод добавляется к заданию 01)
    /**
     * Тема 28, задание 03: tx1 — em.find (detached после commit);
     * сеттер price; tx2 — em.merge(инстанс), commit; возврат цены
     * managed-инстанции, полученной от merge.
     */
    public BigDecimal mergeDetachedChange(Long productId, BigDecimal newPrice) {
        // TODO: тема 28, задание 03
        throw new UnsupportedOperationException("TASK-03");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t28.TASK03Test#mergeOfDetachedChangeExecutesUpdate
```

- Критерий приёмки:
  - тест зелёный;
  - в перехваченном SQL ровно один UPDATE `products`;
  - метод возвращает `newPrice`;
  - цена в БД равна `newPrice`.
- Подсказка (не решение):
  `merge` копирует состояние detached-инстанции на managed-инстанс
  из persistence context — после копирования его текущее состояние
  отличается от собственного snapshot, и при flush появляется
  UPDATE.
