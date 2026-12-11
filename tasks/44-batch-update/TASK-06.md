# Задание 06. Частичный сбой: одна битая строка откатывает saveAll

- Тема: Batch update и массовые операции
- Difficulty: 6/10
- Что нужно сделать:
  1. В сервисе `ProductBatchService` реализуйте метод
     `Map<String, Object> saveBatchWithFailure(String prefix, int count, int badIndex)`
     — batch-вставка партии, в которую ЗАНАРАДО встроена одна битая
     строка:
     - в одной транзакции соберите список из `count + 1` товаров:
       `count` валидных `<prefix>-P1..P<count>` (цена 10.00, остаток
       3, status ACTIVE) и ОДИН битой товар `<prefix>-P<badIndex + 1>`
       с ценой -1.00 (нарушает `@PositiveOrZero`), вставленный на
       позицию `badIndex` (0-based) списка;
     - сохраните список через `productRepository.saveAll(list)`;
     - исключение валидации НЕ перехватывайте внутри лямбды
       транзакции — пусть оно уйдёт за границу `tx.execute` (тогда
       `TransactionTemplate` откатит транзакцию); перехватите его
       воКОЛОК `tx.execute` и соберите отчёт:
       - `attempted` (Integer) — сколько товаров в партия
         (`count + 1`);
       - `failedIndex` (Integer) — позиция битой строки (`badIndex`);
       - `exceptionSimpleName` (String) — имя класса выброшенного
         исключения;
       - `rolledBack` (Boolean) — транзакция откатилась исключением
         (true).
- Суть: batch атомарен: валидные INSERTы перед битой строкой уже
  физически выполнялись (IDENTITY — немедленный INSERT на persist),
  но откат убирает их из БД — частичного результата партии нет.
- Тест вызывает `saveBatchWithFailure("T44-06", 5, 2)` и проверяет
  отчёт (6, 2, "ConstraintViolationException", true); в БД (native)
  0 строк `T44-06-%`; в SQL-логе вокруг вызова ровно 2 выражения
  `insert into products` (валидные строки до битой — выполнены и
  откатаны).
- Стартовый код (добавить в `ProductBatchService`):

```java
    /**
     * Задание 06: частичный сбой batch-вставки. Отчёт:
     * attempted / failedIndex / exceptionSimpleName / rolledBack.
     */
    public Map<String, Object> saveBatchWithFailure(String prefix, int count, int badIndex) {
        // TODO: tx: saveAll(count + 1 товар, badIndex-й — цена -1.00);
        //       исключение уходит за границу tx.execute (откат),
        //       ловитсявокруг него; отчёт.
        throw new UnsupportedOperationException("TASK-06");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t44.TASK06Test#invalidRowRollsBackEntireBatch
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт: `attempted` = 6, `failedIndex` = 2,
    `exceptionSimpleName` = "ConstraintViolationException",
    `rolledBack` = true;
  - в БД 0 строк с именем `T44-06-%`;
  - в SQL-логе вокруг вызова ровно 2 `insert into products`
    (строки P1, P2 — до битой — и ни одного другого DML).
- Подсказка (не решение):
  валидация Bean Validation срабатывает на pre-insert, т.е. прямо в
  `saveAll`: catch внутри лямбды «задержит» транзакцию на коммите, а
  это уже не откат.
