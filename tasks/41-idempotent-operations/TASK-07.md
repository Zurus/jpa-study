# Задание 07. Идемпотентное удаление

- Тема: Идемпотентные операции БД
- Difficulty: 7/10
- Что нужно сделать:
  1. В сервисе `IdempotentOperationsService` добавьте метод
     `Map<String, Object> idempotentDeleteReport(String sku)`
     — операция «удали товар по idempotency key», которую безопасно
     вызывать сколько угодно раз:
     - УДАЛЕНИЕ 1: найти товар по `externalSku = sku`; если найден —
       физически удалить его (hard delete: DELETE из БД, строка
       исчезает), одна транзакция (firstDeleted);
     - УДАЛЕНИЕ 2: повторное удаление того же ключа — товар уже
       отсутствует; операция НЕ должна падать с исключением:
       «не нашёл» — это ЧИСТЫЙ РЕЗУЛЬТАТ (secondNotFound), а не сбой;
     - итог: состояние стабильно — строк с ключом ноль.
     - метод возвращает отчёт, а не выбрасывает исключение наружу.
- Стартовый код (добавить в `IdempotentOperationsService`):

```java
    /**
     * Задание 07: идемпотентное удаление по ключу.
     * <ul>
     *   <li>{@code firstDeleted} (Boolean) — первое удаление нашло и
     *       удалило строку (true);</li>
     *   <li>{@code secondNotFound} (Boolean) — повторное удаление не
     *       нашло строки и завершилось чистым результатом (true);</li>
     *   <li>{@code noException} (Boolean) — повторное удаление не
     *       выбросило исключение (true);</li>
     *   <li>{@code skuRowCount} (Long) — количество строк с ключом
     *       после обоих удалений (0).</li>
     * </ul>
     */
    public Map<String, Object> idempotentDeleteReport(String sku) {
        // TODO: удаление 1 — tx: findByExternalSku(sku) -> есть ->
        //       repository.delete(found) (firstDeleted);
        //       удаление 2 — tx: findByExternalSku(sku) -> пусто ->
        //       secondNotFound=true, без исключения; отчёт.
        throw new UnsupportedOperationException("TASK-07");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t41.TASK07Test#repeatDeleteIsCleanNoOp
```

- Критерий приёмки:
  - тест зелёный;
  - товар с ключом `T41-07-sku` существует до вызова;
  - `idempotentDeleteReport("T41-07-sku")` → `firstDeleted = true`,
    `secondNotFound = true`, `noException = true`, `skuRowCount = 0`;
  - в БД (native-SELECT) строк с ключом нет.
- Почему «не нашёл» — это результат, а не ошибка:
  - идемпотентная операция определяется по результату: повтор с теми же
    входами обязан завершиться успешно и не менять состояние;
  - «строка уже удалена» — легитимное состояние для операции «удали по
    ключу», поэтому отсутствие строки возвращается как результат
    (secondNotFound), а не как исключение;
  - именно поэтому повторный вызов безопасен при at-least-once доставке.
- Границы темы:
  - тема 27 — механика soft delete (`@SQLDelete`/`@Where`, строка
    скрывается); здесь удаление физическое, объект изучения — поведение
    ПОВТОРНОГО удаления (чистый результат, а не исключение);
  - тема 38 — soft delete и уникальность; здесь флагов удаления нет,
    уникальные значения не «занимают» ничего — строка стёрта.
- Подсказка (не решение):
  - используйте поиск по ключу (`findByExternalSku`), а не
    `deleteById`: idempotency key — это и есть адресация операции;
  - `JpaRepository.deleteById` для несуществующего id — no-op, но он
    не говорит «не нашёл» — его результат в отчёт не попадает;
  - после `delete` в той же транзакции flush/commit фиксирует DELETE.
