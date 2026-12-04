# Задание 02. Изменение detached-инстанса без merge — 0 UPDATE

- Тема: Dirty checking и snapshot
- Difficulty: 2/10
- Что нужно сделать:
  Добавьте в `DirtyCheckingService` метод
  `BigDecimal detachedChangeWithoutMerge(Long productId, BigDecimal newPrice)`.
  Поведение: в транзакции 1 загрузите товар `em.find(Product.class,
  productId)` и завершите транзакцию (инстанс теперь detached);
  измените у ЭТОЙ инстанции `price` сеттером — вне persistence
  context, БЕЗ `em.merge` и БЕЗ `save`; затем откройте и завершите
  транзакцию 2 (пустой commit — она об инстансе ничего не знает).
  Возвращайте цену инстанса в памяти.
  Тест проверяет: метод вернул новую цену (изменение в памяти
  совершилось), в перехваченном SQL ни одного UPDATE/INSERT/DELETE по
  `products`, а цена в БД осталась прежней (native-SELECT).
- Стартовый код:

```java
// DirtyCheckingService.java (метод добавляется к заданию 01)
    /**
     * Тема 28, задание 02: tx1 — em.find (после commit инстанс
     * detached); сеттер price на detached-инстанции (БЕЗ merge);
     * tx2 — пустой commit; возврат цены в памяти.
     */
    public BigDecimal detachedChangeWithoutMerge(Long productId, BigDecimal newPrice) {
        // TODO: тема 28, задание 02
        throw new UnsupportedOperationException("TASK-02");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t28.TASK02Test#detachedChangeWithoutMergeLeavesDatabaseUntouched
```

- Критерий приёмки:
  - тест зелёный;
  - метод возвращает `newPrice` (изменение в памяти есть);
  - UPDATE по `products` в перехваченном SQL отсутствуют, INSERT/
    DELETE отсутствуют;
  - цена в БД не изменилась.
- Подсказка (не решение):
  snapshot принадлежит persistence context, который загрузил
  инстанс; после commit ни одна сессия не знает об этой инстанции,
  и сравнивать её «текущее» состояние не с чем.
