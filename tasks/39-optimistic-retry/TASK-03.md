# Задание 03. Повторная загрузка и повторная попытка

- Тема: Optimistic retry и идемпотентность
- Difficulty: 3/10
- Что нужно сделать:
  Добавьте в `OptimisticRetryService` метод задания: корректный
  retry для read-modify-write операции `stock += delta` (аргументы —
  id товара, дельта int). Сценарий: метод сначала забирает копию
  товара (v0); затем «конкурент» в отдельной транзакции повышает
  version строки, не трогая остаток (например, меняя цену). Первая
  попытка применяет дельту к устаревшей копии и коммитит — версионный
  конфликт (перехватывается). Вторая попытка ОБЯЗАНА заново загрузить
  актуальное состояние и заново применить дельту к нему. Итог: дельта
  учтена ровно один раз (50 + 7 = 57 при дельте 7), version поднята
  дважды (конкурент + успешная попытка). Метод возвращает отчёт.
- Стартовый код:

```java
    /**
     * Retry с повторной загрузкой для операции stock += delta:
     * <ul>
     *   <li>{@code conflictSeen} (Boolean) — первая попытка
     *       (устаревшая копия) завершилась версионным конфликтом;</li>
     *   <li>{@code attempts} (Long) — всего попыток: одна с конфликтом
     *       и одна успешная (2);</li>
     *   <li>{@code finalStock} (Long) — итоговый остаток: дельта
     *       учтена ровно один раз;</li>
     *   <li>{@code finalVersion} (Long) — итоговая version: конкурент
     *       (v0 -> v1) + успешная попытка (v1 -> v2).</li>
     * </ul>
     */
    public Map<String, Object> reloadAndRetryReport(Long id, int delta) {
        // TODO: копия v0 -> конкурент повышает version (остаток не
        //       трогает) -> попытка 1 от копии (конфликт) -> попытка 2:
        //       fresh load + дельта к свежему состоянию -> commit;
        //       отчёт attempts/conflictSeen/finalStock/finalVersion.
        throw new UnsupportedOperationException("TASK-03");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t39.TASK03Test#reloadAndReapplyDeltaSucceedsOnRetry
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт: `conflictSeen = true`, `attempts = 2`, `finalStock = 57`,
    `finalVersion = 2`;
  - в БД (native-SELECT) `stock_quantity = 57`, `version = 2`.
- Подсказка (не решение):
  - повтор от той же устаревшей копии — вечный конфликт: ключевое
    слово темы — «заново загрузить» перед каждым retry;
  - для relative-операции (`+= delta`) повторное применение к свежей
    копии безопасно, для absolute- (`stock = X`) — нет.
