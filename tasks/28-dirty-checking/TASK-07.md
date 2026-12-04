# Задание 07. readOnly-транзакция — dirty checking отключён

- Тема: Dirty checking и snapshot
- Difficulty: 7/10
- Что нужно сделать:
  Добавьте в `DirtyCheckingService` метод
  `BigDecimal readOnlyDirtyChange(Long productId, BigDecimal newPrice)`.
  Сам метод является границей транзакции — аннотация
  `@Transactional(readOnly = true)` (внутри `TransactionTemplate` не
  используйте). Поведение: загрузите товар `em.find(Product.class,
  productId)`, измените `price` сеттером на `newPrice`, возвращайте
  цену инстанции в памяти. Метод не должен выбрасывать исключений.
  Тест проверяет: метод вернул `newPrice` без исключения, в
  перехваченном SQL UPDATE по `products` отсутствуют ВСЕГО (в этом
  стеке readOnly отключает dirty checking — выражение UPDATE не
  выполняется, а не откатывается), а цена в БД осталась прежней.
- Стартовый код:

```java
// DirtyCheckingService.java (метод добавляется к заданию 01)
    /**
     * Тема 28, задание 07: метод — граница readOnly-транзакции;
     * em.find, сеттер price, возврат цены в памяти; исключений
     * нет, в БД изменений нет.
     */
    @Transactional(readOnly = true)
    public BigDecimal readOnlyDirtyChange(Long productId, BigDecimal newPrice) {
        // TODO: тема 28, задание 07
        throw new UnsupportedOperationException("TASK-07");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t28.TASK07Test#readOnlyTransactionSkipsDirtyUpdate
```

- Критерий приёмки:
  - тест зелёный;
  - метод вернул `newPrice`, исключений нет;
  - UPDATE по `products` в перехваченном SQL отсутствуют вовсе;
  - цена в БД не изменилась.
- Подсказка (не решение):
  в стеке Hibernate 6 + Spring `readOnly` — подсказка, а не guard:
  dirty-UPDATE в такой транзакции молча не выполняется, и «только
  чтение» здесь обеспечивается отключённым dirty checking, а не
  проверкой на запись.
