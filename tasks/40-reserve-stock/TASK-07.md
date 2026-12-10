# Задание 07. Откат резерва при ошибке следующего шага

- Тема: Пессимистичная блокировка: reserve stock
- Difficulty: 7/10
- Что нужно сделать:
  1. В сервисе добавьте метод
     `Map<String, Object> rollbackReserveReport(Long id, int qty)` —
     резервирование, в котором шаг ПОСЛЕ вычета остатка падает:
     - одна транзакция: `findForReserve(id)` (PESSIMISTIC_WRITE) →
       проверка «остаток >= qty» → `stock -= qty` → шаг «выдать
       voucher», который в этом задании ВСЕГДА падает
       (`RuntimeException`, симуляция недоступного внешнего сервиса);
     - исключение должно уйти за пределы тела транзакции
       (`TransactionTemplate` сделает rollback) — перехватывается
       снаружи;
     - после отката метод проверяет здоровье строки: делает НОВУЮ
       бронь одной единицы (логика задания 01) — она должна пройти
       немедленно (строка не заперта «навсегда», не «загрязнена»);
     - отчёт:
       - `stepFailed` (Boolean) — шаг «voucher» упал (true);
       - `stockAfter` (Long) — остаток после отката (вычет qty
         отменён — прежний остаток);
       - `nextReserveSucceeded` (Boolean) — новая бронь 1 единицы
         после отката прошла (true);
       - `stockAfterNext` (Long) — остаток после этой брони.
- Стартовый код (добавить в `StockReserveService`):

```java
    /**
     * Задание 07: в одной транзакции: блокирующая выборка ->
     * stock -= qty -> падающий шаг (RuntimeException). Откат должен
     * отменить вычет; затем успешная новая бронь 1 единицы.
     * Отчёт: stepFailed (Boolean) / stockAfter (Long) /
     * nextReserveSucceeded (Boolean) / stockAfterNext (Long).
     */
    public Map<String, Object> rollbackReserveReport(Long id, int qty) {
        // TODO: tx { findForReserve -> check -> stock -= qty ->
        //           throw new RuntimeException("voucher service unavailable") }
        //       (исключение выходит из tx.execute и перехватывается
        //       снаружи); затем новая бронь 1 единицы; отчёт.
        throw new UnsupportedOperationException("TASK-07");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t40.TASK07Test#rollbackOnFailingStepRestoresStock
```

- Критерий приёмки:
  - тест зелёный;
  - товар с остатком 10: `rollbackReserveReport(id, 3)` →
    `stepFailed = true`, `stockAfter = 10` (вычет на 3 откатился),
    `nextReserveSucceeded = true`, `stockAfterNext = 9`;
    в БД (native-SELECT) остаток 9.
- Границы темы:
  - механика rollback/propagation введена в теме 19, контраст
    оптимистичного и пессимистичного — в теме 20/09; здесь — конкретный
    сценарий резерва: вычет, сделанный под блокировкой, откатывается
    вместе с упавшим шагом, и строка после отката здорова (следующая
    бронь проходит без ожидания и ошибок).
- Подсказка (не решение):
  - падение шага обязательно ВНУТРИ той же транзакции, что и вычет:
    если закоммитить вычет отдельной транзакцией до падающего шага,
    «отката» не будет и тест увидит остаток 7;
  - `TransactionTemplate` откатывает транзакцию, когда из `execute`
    выходит `RuntimeException` — ловите снаружи, а не внутри тела.
