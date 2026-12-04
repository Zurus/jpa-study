# Задание 10. Ловушка: два изменения с промежуточным flush

- Тема: Dirty checking и snapshot
- Difficulty: 10/10
- Что нужно сделать:
  Добавьте в `DirtyCheckingService` метод
  `Object[] doubleChangeWithIntermediateFlush(Long productId, BigDecimal firstPrice, BigDecimal secondPrice)`.
  Поведение: в ОДНОЙ транзакции:
  1) загрузите товар `em.find(Product.class, productId)`;
  2) `setPrice(firstPrice)`;
  3) явный `em.flush()`;
  4) прочитайте цену из БД native-запросом (в той же транзакции);
  5) `setPrice(secondPrice)`;
  6) commit.
  Возвращайте `Object[] {цена, прочитанная из БД после первого
  flush, цена в памяти}`.
  Тест (товар с ценой 10.00, first = 20.00, second = 30.00)
  проверяет: после первого flush БД в пределах транзакции уже видит
  первую цену (20.00); в перехваченном SQL ровно ДВА UPDATE по
  `products` — flush обновляет snapshot до продёрнутого состояния,
  поэтому второе изменение — новая разница относительно НОВОГО
  snapshot и даёт второй UPDATE; итоговое состояние БД после commit
  — вторая цена (30.00).
- Стартовый код:

```java
// DirtyCheckingService.java (метод добавляется к заданию 01)
    /**
     * Тема 28, задание 10: одна транзакция — em.find,
     * setPrice(firstPrice), em.flush(), native-чтение цены,
     * setPrice(secondPrice), commit; возврат
     * {ценаИзБДПослеПервогоFlush, ценаВПамяти}.
     */
    public Object[] doubleChangeWithIntermediateFlush(Long productId,
                                                      BigDecimal firstPrice,
                                                      BigDecimal secondPrice) {
        // TODO: тема 28, задание 10
        throw new UnsupportedOperationException("TASK-10");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t28.TASK10Test#intermediateFlushResnapshotsState
```

- Критерий приёмки:
  - тест зелёный;
  - метод возвращает {20.00, 30.00} — промежуточное состояние уже
    в БД, в памяти вторая цена;
  - в перехваченном SQL ровно два UPDATE `products` (не один:
    snapshot обновляется каждым flush);
  - итоговое состояние БД — вторая цена (30.00).
- Подсказка (не решение):
  flush — не «конец» dirty checking, а обновление snapshot до
  продёрнутого состояния: всё, что изменено после flush, сравнивается
  уже с новым snapshot и даёт новое `EntityUpdateAction`.
