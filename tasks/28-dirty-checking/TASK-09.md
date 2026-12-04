# Задание 09. Сеттер с тем же значением — 0 UPDATE

- Тема: Dirty checking и snapshot
- Difficulty: 9/10
- Что нужно сделать:
  Добавьте в `DirtyCheckingService` метод
  `BigDecimal writeBackCurrentValue(Long productId)`.
  Поведение: в ОДНОЙ транзакции загрузите товар
  `em.find(Product.class, productId)`, вызовите на нём
  `setPrice(...)`, передав в сеттер ТЕКУЩЕЕ значение (то самое, что
  только что загружено из БД), и завершите транзакцию (commit).
  Возвращайте цену товара.
  Тест проверяет: сеттер был вызван (метод вернул цену, равную цене
  в БД), в перехваченном SQL UPDATE по `products` отсутствуют —
  «изменение» в то же значение разницы со snapshot не создаёт, — и
  что строка в БД не изменилась ни по цене, ни по остатку.
- Стартовый код:

```java
// DirtyCheckingService.java (метод добавляется к заданию 01)
    /**
     * Тема 28, задание 09: одна транзакция — em.find, setPrice с
     * тем же значением, что в БД, commit; возврат цены.
     */
    public BigDecimal writeBackCurrentValue(Long productId) {
        // TODO: тема 28, задание 09
        throw new UnsupportedOperationException("TASK-09");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t28.TASK09Test#sameValueAsSnapshotProducesNoUpdate
```

- Критерий приёмки:
  - тест зелёный;
  - метод возвращает цену, равную цене в БД;
  - UPDATE по `products` в перехваченном SQL отсутствуют;
  - строка в БД не изменилась (цена и остаток как были).
- Подсказка (не решение):
  dirty checking сравнивает ЗНАЧЕНИЯ полей с snapshot, а не считает
  вызовы сеттеров — запись значения, равного снимку, dirty-
  состояния не создаёт, и flushу делать по этой сущности нечего.
