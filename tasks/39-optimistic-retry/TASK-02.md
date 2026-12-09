# Задание 02. OptimisticLockingFailureException: две границы одного конфликта

- Тема: Optimistic retry и идемпотентность
- Difficulty: 2/10
- Что нужно сделать:
  Добавьте в `OptimisticRetryService` метод задания: на одном товаре
  (стартовая цена 10.00, версия 0) проведите две независимые пары
  «победитель/проигравший», каждая с приростом цены +1.00:
  1. пара границы Spring Data: победитель обновляет цену через
     `productRepository.save` (коммит, v0 -> v1); проигравший
     сохраняет устаревшую копию с приростом — на границе репозитория
     перехватите исключение и запишите его simple-имя;
  2. пара границы JPA: победитель обновляет цену через `em.merge`
     (коммит, v1 -> v2); проигравший делает `em.merge` устаревшей
     копии — перехватите JPA-исключение и запишите его simple-имя и
     simple-имя причины.
  UPDATE проигравших не выполняется: цену поднимают только
  победители (10.00 -> 12.00, version 0 -> 2). Метод возвращает
  отчёт, а не выбрасывает исключение.
- Стартовый код:

```java
    /**
     * Типы исключений версионного конфликта на двух границах:
     * <ul>
     *   <li>{@code repoExceptionName} (String) — simple-имя
     *       исключения от `productRepository.save(устаревшая копия)`;</li>
     *   <li>{@code mergeExceptionName} (String) — simple-имя JPA-
     *       исключения от `em.merge(устаревшая копия)`;</li>
     *   <li>{@code mergeCauseName} (String) — simple-имя причины
     *       JPA-исключения (та же причина и у исключения
     *       репозиторийной границы);</li>
     *   <li>{@code finalPrice} (BigDecimal) — итоговая цена
     *       (10.00 + 1.00 + 1.00 = 12.00, только победители);</li>
     *   <li>{@code finalVersion} (Long) — итоговая version (2: по
     *       одному за каждого победителя).</li>
     * </ul>
     */
    public Map<String, Object> exceptionReport(Long id) {
        // TODO: две пары «победитель (save / merge) -> проигравший
        //       (save / merge устаревшей копии)», +1.00 к цене;
        //       имена исключений и причины в отчёт.
        throw new UnsupportedOperationException("TASK-02");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t39.TASK02Test#exceptionTypesOnBothBoundaries
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт: `repoExceptionName = "ObjectOptimisticLockingFailureException"`,
    `mergeExceptionName = "OptimisticLockException"`,
    `mergeCauseName = "StaleObjectStateException"`, `finalPrice =
    12.00`, `finalVersion = 2`;
  - в БД (native-SELECT) `price = 12.00`, `version = 2`.
- Подсказка (не решение):
  - Spring Data оборачивает JPA-исключение в собственный подтип
    `OptimisticLockingFailureException` — «тип на границе» зависит от
    того, где вы остановились: `repository.save` или `em.merge`;
  - причину читают через `getCause()`.
