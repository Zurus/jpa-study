# Задание 07. Retry для неидемпотентной операции: гонка по одному ключу

- Тема: Optimistic retry и идемпотентность
- Difficulty: 7/10
- Что нужно сделать:
  Добавьте в `OptimisticRetryService` метод задания: детерминированная
  симуляция гонки двух «запросов» с ОДНИМ idempotency-ключом на
  неидемпотентной операции списания (аргументы — ключ, id товара,
  дельта). Сценарий: «запрос 1» увидел «ключа нет» и забрал копию
  товара в версии v0; «запрос 2» выиграл гонку — списал дельту и
  зафиксировал ключ (v0 -> v1, commit). Попытка «запроса 1»
  закоммитить свою устаревшую копию терпит версионный конфликт
  (перехватывается, его simple-имя попадает в отчёт). После конфликта
  «запрос 1» перечитывает ключ — он уже занят — и переходит в replay:
  повторного списания НЕ происходит. Итог: списание ровно одно
  (100 - 5 = 95), по ключу ровно одна запись (победителя гонки).
  Метод возвращает отчёт, а не выбрасывает исключение.
- Стартовый код:

```java
    /**
     * Гонка двух «запросов» с одним idempotency-ключом:
     * <ul>
     *   <li>{@code conflictCaught} (Boolean) — попытка «запроса 1»
     *       завершилась версионным конфликтом;</li>
     *   <li>{@code conflictExceptionName} (String) — simple-имя
     *       перехваченного конфликта: ObjectOptimisticLockingFailureException
     *       на границе репозитория или OptimisticLockException на
     *       границе em.merge;</li>
     *   <li>{@code replayed} (Boolean) — после конфликта «запрос 1»
     *       видит занятый ключ и переходит в replay;</li>
     *   <li>{@code stock} (Long) — итоговый остаток: одно списание
     *       (95, а не 90);</li>
     *   <li>{@code recordCountByKey} (Long) — одна запись по ключу
     *       (победителя гонки).</li>
     * </ul>
     */
    public Map<String, Object> racingKeysReport(String key, Long id, int delta) {
        // TODO: 1) tx: ключ свободен + копия v0 («запрос 1»);
        //       2) tx: «запрос 2» — списание + persist ключа, commit;
        //       3) tx: «запрос 1» сохраняет устаревшую копию ->
        //          конфликт, имя в отчёт;
        //       4) «запрос 1» перечитывает ключ -> занят -> replay;
        //       отчёт conflictCaught/conflictExceptionName/replayed/
        //       stock/recordCountByKey.
        throw new UnsupportedOperationException("TASK-07");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t39.TASK07Test#racingSameKeyResolvesToSingleExecution
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт: `conflictCaught = true`, `conflictExceptionName` — одно из
    `ObjectOptimisticLockingFailureException` /
    `OptimisticLockingFailureException` / `OptimisticLockException`,
    `replayed = true`, `stock = 95`, `recordCountByKey = 1`;
  - в БД (native-SELECT) `stock_quantity = 95`, одна запись по ключу.
- Подсказка (не решение):
  - retry после конфликта НЕ должен «просто повторить списание»:
    прежде чем действовать, он обязан перечитать ключ — гонка
    разрешилась до него;
  - именно поэтому retry безопасен только для операций, где
    «узнать, уже делалось ли» дешевле и надёжнее повторения.
