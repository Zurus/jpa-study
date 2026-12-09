# Задание 06. Повторный вызов операции с тем же idempotency key

- Тема: Optimistic retry и идемпотентность
- Difficulty: 6/10
- Что нужно сделать:
  Добавьте в `OptimisticRetryService` метод задания: неидемпотентная
  операция (списание `stock -= delta`) за idempotency-ключом
  (аргументы — ключ String, id товара, дельта int). Первый вызов
  выполняет списание в одной транзакции и фиксирует запись
  `IdempotencyRecord` (ключ + строковый результат операции) — ключ и
  данные списания коммитятся вместе. Повторный вызов с тем же ключом
  операцию НЕ выполняет и возвращает сохранённый результат (replay):
  списание происходит ровно один раз (100 - 7 = 93), по ключу в
  таблице `idempotency_records` ровно одна запись. Метод возвращает
  отчёт.
- Стартовый код:

```java
    /**
     * Списание stock за idempotency-ключом:
     * <ul>
     *   <li>{@code executed} (Boolean) — операция выполнена этим
     *       вызовом (true только у первого вызова);</li>
     *   <li>{@code replayed} (Boolean) — вызов вернул сохранённый
     *       результат по уже занятому ключу (true только у
     *       повторного);</li>
     *   <li>{@code stock} (Long) — остаток после вызова (93 у обоих
     *       вызовов: списание не повторилось);</li>
     *   <li>{@code result} (String) — результат операции: формат на
     *       выбор сервиса, но повторный вызов возвращает ровно то же
     *       значение, что и первый (читается из IdempotencyRecord);</li>
     *   <li>{@code recordCountByKey} (Long) — число строк в
     *       idempotency_records по ключу (всегда 1 — вторая запись
     *       не создаётся).</li>
     * </ul>
     */
    public Map<String, Object> keyedOperationReport(String key, Long id, int delta) {
        // TODO: одна транзакция: findByKey; занят -> replay (result из
        //       записи, без DML по продукту); свободен -> stock -= delta,
        //       save + persist IdempotencyRecord(key, result) в том же
        //       commit'е; отчёт executed/replayed/stock/result/count.
        throw new UnsupportedOperationException("TASK-06");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t39.TASK06Test#sameKeyReplaysWithoutReexecuting
```

- Критерий приёмки:
  - тест зелёный;
  - первый вызов: `executed = true`, `replayed = false`,
    `stock = 93`, `result` — строка, `recordCountByKey = 1`;
  - повторный вызов с тем же ключом: `executed = false`,
    `replayed = true`, `stock = 93` (не 86!), тот же `result`,
    `recordCountByKey = 1`;
  - в БД (native-SELECT) `stock_quantity = 93`, одна запись по ключу.
- Подсказка (не решение):
  - ключ и эффект должны жить в ОДНОМ commit'е: «списал, но не
    зафиксировал ключ» — окно, в котором повтор списывает дважды;
  - UNIQUE-колонка `op_key` — страховка от двух записей по одному
    ключу, но не замена проверке в начале операции.
