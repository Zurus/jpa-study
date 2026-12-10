# Задание 04. Уникальное ограничение на idempotency key

- Тема: Идемпотентные операции БД
- Difficulty: 4/10
- Что нужно сделать:
  1. В сервисе `IdempotentOperationsService` добавьте метод
     `Map<String, Object> uniqueKeyViolationReport(String sku, String name, String price)`
     — демонстрация защитной роли UNIQUE-ограничения:
     - первая транзакция: создать товар с `externalSku = sku`
       (firstCreated);
     - вторая транзакция: НАПРЯМУЮ `save` второго товара с тем же
       `externalSku` БЕЗ get-or-check из задания 01 — так ведёт себя
       «клиент», чья проверка «строки ещё нет» проскочила в гонке
       (оба «увидели» отсутствие);
     - нарушение UNIQUE перехватывается на границе второй
       транзакции (simple-имя исключения — в отчёт);
     - после этого строка с ключом остаётся одна.
     - метод возвращает отчёт, а не выбрасывает исключение наружу.
- Стартовый код (добавить в `IdempotentOperationsService`):

```java
    /**
     * Задание 04: UNIQUE-ограничение как последняя линия защиты.
     * <ul>
     *   <li>{@code firstCreated} (Boolean) — первая строка создана
     *       (true);</li>
     *   <li>{@code secondInsertRejected} (Boolean) — прямой второй
     *       INSERT с тем же ключом отклонён ограничением (true);</li>
     *   <li>{@code exceptionName} (String) — simple-имя перехваченного
     *       исключения на границе транзакции Spring
     *       (ожидается DataIntegrityViolationException);</li>
     *   <li>{@code skuRowCount} (Long) — количество строк с ключом
     *       после попытки (0 или 1).</li>
     * </ul>
     */
    public Map<String, Object> uniqueKeyViolationReport(String sku, String name,
                                                        String price) {
        // TODO: tx1 — save(товар с sku); tx2 — save(ЕЩЁ ОДИН товар с тем
        //       же sku) без проверки; catch на границе tx2 ->
        //       exceptionName; свежее чтение -> skuRowCount; отчёт.
        throw new UnsupportedOperationException("TASK-04");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t41.TASK04Test#uniqueConstraintRejectsSecondInsertWithSameKey
```

- Критерий приёмки:
  - тест зелёный;
  - `uniqueKeyViolationReport("T41-04-sku", "T41-04-widget", "10.00")` →
    `firstCreated = true`, `secondInsertRejected = true`,
    `exceptionName = "DataIntegrityViolationException"`,
    `skuRowCount = 1`; в БД (native-SELECT) ровно одна строка с ключом.
- Почему это важно (а не повтор задания 01):
  - get-or-check задания 01 — проверка приложения; в гонке два «клиента»
    могут одновременно решить «строки нет» и оба пойти в INSERT;
  - UNIQUE-ограничение — гарантия базы: второй INSERT отклонён,
    инвариант «одна строка на ключ» сохранён независимо от того,
    что делала логика приложения;
  - это и есть «deduplication через уникальное ограничение».
- Границы темы:
  - в теме 38 уникальные значения изучались в конфликте с soft-deleted
    строками (deleted-строка занимает email); здесь флаг удаления нет —
    ограничение охраняет идемпотентность прямого создания;
  - в теме 39 гонка по одному ключу разрешалась версионным конфликтом
    + replay; здесь два INSERT'а с одним ключом — проигравший отклонён
    ограничением, replay не нужен: победитель уже в БД.
- Подсказка (не решение):
  - нарушение проявляется при flush/commit второй транзакции:
    `save` сам по себе не «падает», падает `TransactionTemplate.execute`;
  - перехватывайте исключение снаружи `tx.execute`, а не внутри;
  - simple-имя на границе Spring в этом окружении —
    `DataIntegrityViolationException` (проверено экспериментально);
  - `skuRowCount` честно считается через `findByExternalSku`: UNIQUE
    гарантирует, что строк с ключом не больше одной.
