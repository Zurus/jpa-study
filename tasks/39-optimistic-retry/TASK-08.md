# Задание 08. Конфликт при обновлении нескольких Product

- Тема: Optimistic retry и идемпотентность
- Difficulty: 8/10
- Что нужно сделать:
  Добавьте в `OptimisticRetryService` метод задания: конфликт в
  транзакции, обновляющей НЕСКОЛЬКО товаров (аргументы — id товара A,
  id товара B, новая цена A, новая цена B). Попытка ставит цены A и B
  от устаревших копий (обе v0) в ОДНОЙ транзакции; конкурент успевает
  поднять version только B (в отдельной транзакции, меняя любую цену
  B). Конфликт B откатывает ВЕСЬ attempt целиком: изменение A, которое
  само по себе не конфликтовало, тоже теряется — проверьте это по
  свежей цене A сразу после отката (она ещё не равна целевой). Retry
  обязан заново загрузить и пере-применить ОБА изменения, а не только
  конфликтующее. Итог: цены A и B целевые, version A = 1 (только
  retry), version B = 2 (конкурент + retry). Метод возвращает отчёт.
- Стартовый код:

```java
    /**
     * Версионный конфликт в много-сущностной транзакции:
     * <ul>
     *   <li>{@code firstAttemptRolledBack} (Boolean) — первая
     *       попытка откатилась целиком: непострадавшее изменение A
     *       не сохранилось (свежая цена A сразу после отката не
     *       целевая);</li>
     *   <li>{@code priceAApplied} (Boolean) — после retry цена A
     *       целевая;</li>
     *   <li>{@code priceBApplied} (Boolean) — после retry цена B
     *       целевая;</li>
     *   <li>{@code finalVersionA} (Long) — у A version поднялась
     *       один раз (только retry; конкурент A не трогал);</li>
     *   <li>{@code finalVersionB} (Long) — у B version поднялась два
     *       раза: конкурент и retry.</li>
     * </ul>
     */
    public Map<String, Object> multiProductConflictReport(Long aId, Long bId,
                                                          BigDecimal priceA,
                                                          BigDecimal priceB) {
        // TODO: 1) копия A и копия B (обе v0);
        //       2) конкурент: своя tx — изменение B (version +1);
        //       3) attempt 1: одна tx — цены A и B с копий -> conflict,
        //          откат; проверить по свежей цене A, что A откатилось;
        //       4) retry: fresh load A и B -> обе цены -> commit;
        //       отчёт firstAttemptRolledBack/priceAApplied/priceBApplied/
        //       finalVersionA/finalVersionB.
        throw new UnsupportedOperationException("TASK-08");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t39.TASK08Test#multiProductConflictRollsBackWholeTransaction
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт: `firstAttemptRolledBack = true`, `priceAApplied = true`,
    `priceBApplied = true`, `finalVersionA = 1`, `finalVersionB = 2`;
  - в БД (native-SELECT) цена A = 55.55, цена B = 66.66,
    version A = 1, version B = 2.
- Подсказка (не решение):
  - версионный конфликт «заразит» любую транзакцию: в retry нужно
    пересобирать из fresh-копий ВСЁ, что attempt собирался записать,
    а не только конфликтующую сущность;
  - частичного сохранения попытки не бывает — commit атомен.
