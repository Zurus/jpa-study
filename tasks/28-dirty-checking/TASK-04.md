# Задание 04. Rollback — dirty-UPDATE не записывается

- Тема: Dirty checking и snapshot
- Difficulty: 4/10
- Что нужно сделать:
  Добавьте в `DirtyCheckingService` метод
  `BigDecimal rolledBackDirtyChange(Long productId, BigDecimal newPrice)`.
  Поведение: в ОДНОЙ транзакции загрузите товар
  `em.find(Product.class, productId)`, измените `price` сеттером на
  `newPrice`, пометьте транзакцию на откат — `status.setRollbackOnly()`
  на `TransactionStatus` из колбэка (исключение наружу НЕ
  пробрасывается) — и завершите метод. Возвращайте цену инстанции в
  памяти (она «видит» своё изменение, хотя транзакция откатится).
  Тест проверяет: метод вернул `newPrice`, в перехваченном SQL ни
  одного UPDATE по `products` (rollback не выполняет flush —
  dirty-состояние умирает без DML), а цена в БД осталась прежней.
- Стартовый код:

```java
// DirtyCheckingService.java (метод добавляется к заданию 01)
    /**
     * Тема 28, задание 04: одна транзакция — em.find, сеттер
     * price, status.setRollbackOnly(); возврат цены в памяти
     * (транзакция откатится, в БД изменений нет).
     */
    public BigDecimal rolledBackDirtyChange(Long productId, BigDecimal newPrice) {
        // TODO: тема 28, задание 04
        throw new UnsupportedOperationException("TASK-04");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t28.TASK04Test#rollbackDiscardsDirtyUpdate
```

- Критерий приёмки:
  - тест зелёный;
  - метод возвращает `newPrice`;
  - UPDATE по `products` в перехваченном SQL отсутствуют;
  - цена в БД не изменилась.
- Подсказка (не решение):
  при rollback Hibernate не делает flush: сущность и её snapshot
  просто выкидываются из persistence context, и сравнение, из
  которого мог бы родиться UPDATE, не происходит.
