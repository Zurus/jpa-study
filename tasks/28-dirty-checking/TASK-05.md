# Задание 05. em.clear() до flush — snapshot выброшен

- Тема: Dirty checking и snapshot
- Difficulty: 5/10
- Что нужно сделать:
  Добавьте в `DirtyCheckingService` метод
  `BigDecimal clearedBeforeFlushChange(Long productId, BigDecimal newPrice)`.
  Поведение: в ОДНОЙ транзакции загрузите товар
  `em.find(Product.class, productId)`, измените `price` сеттером на
  `newPrice`, затем выполните `em.clear()` и завершите транзакцию
  (commit). Возвращайте цену инстанции в памяти — после `clear()`
  инстанс detached, но поле хранит новое значение.
  Тест проверяет: метод вернул `newPrice` (изменение в памяти
  совершилось), в перехваченном SQL ни одного UPDATE по `products`
  (`clear()` выбросил и инстанс, и snapshot — к моменту flush
  сравнивать нечего), а цена в БД осталась прежней.
- Стартовый код:

```java
// DirtyCheckingService.java (метод добавляется к заданию 01)
    /**
     * Тема 28, задание 05: одна транзакция — em.find, сеттер
     * price, em.clear(), commit; возврат цены в памяти.
     */
    public BigDecimal clearedBeforeFlushChange(Long productId, BigDecimal newPrice) {
        // TODO: тема 28, задание 05
        throw new UnsupportedOperationException("TASK-05");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t28.TASK05Test#clearBeforeFlushDiscardsChange
```

- Критерий приёмки:
  - тест зелёный;
  - метод возвращает `newPrice`;
  - UPDATE по `products` в перехваченном SQL отсутствуют;
  - цена в БД не изменилась.
- Подсказка (не решение):
  `em.clear()` сбрасывает persistence context целиком — вместе с
  инстансами и их snapshot; dirty checking при flush не имеет
  объекта, к которому мог бы «приложить» текущее состояние.
