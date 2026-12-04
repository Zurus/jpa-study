# Задание 06. flush, потом clear — UPDATE уже записан

- Тема: Dirty checking и snapshot
- Difficulty: 6/10
- Что нужно сделать:
  Добавьте в `DirtyCheckingService` метод
  `BigDecimal flushedThenClearedChange(Long productId, BigDecimal newPrice)`.
  Поведение: в ОДНОЙ транзакции загрузите товар
  `em.find(Product.class, productId)`, измените `price` сеттером на
  `newPrice`, выполните явный `em.flush()`, затем `em.clear()`, и
  завершите транзакцию (commit). Возвращайте цену инстанции в
  памяти.
  Тест проверяет: в перехваченном SQL ровно ОДИН UPDATE по
  `products` (flush выполнил сравнение «текущее vs snapshot» и
  прописал UPDATE ДО того, как `clear()` выбросил инстанс), метод
  вернул `newPrice`, и цена в БД равна `newPrice`.
- Стартовый код:

```java
// DirtyCheckingService.java (метод добавляется к заданию 01)
    /**
     * Тема 28, задание 06: одна транзакция — em.find, сеттер
     * price, em.flush(), em.clear(), commit; возврат цены в
     * памяти.
     */
    public BigDecimal flushedThenClearedChange(Long productId, BigDecimal newPrice) {
        // TODO: тема 28, задание 06
        throw new UnsupportedOperationException("TASK-06");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t28.TASK06Test#flushBeforeClearKeepsUpdatePersisted
```

- Критерий приёмки:
  - тест зелёный;
  - в перехваченном SQL ровно один UPDATE `products`;
  - метод возвращает `newPrice`;
  - цена в БД равна `newPrice` (последующий `clear()` UPDATE не
    отменяет).
- Подсказка (не решение):
  порядок операций решает всё: `flush()` превращает dirty-состояние
  в выполненное DML-действие, а `clear()`, вызванный позже, влияет
  только на persistence context, а не на уже записанный SQL.
