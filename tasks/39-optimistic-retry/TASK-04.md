# Задание 04. Ограничение количества retry

- Тема: Optimistic retry и идемпотентность
- Difficulty: 4/10
- Что нужно сделать:
  Добавьте в `OptimisticRetryService` метод задания: bounded retry
  на «горячей» строке (аргументы — id товара, `maxAttempts` int,
  дельта цены BigDecimal). «Горячая» строка: перед КАЖДЫМ attempt
  конкурент успевает закоммитить своё обновление (+1.00 к цене),
  поэтому каждая попытка терпит версионный конфликт. Метод обязан
  остановиться ровно на `maxAttempts` попытках — без бесконечного
  цикла — и вернуть отчёт об истощении (счётчик попыток,
  succeeded = false, exhausted = true), а не выбросить исключение.
  Дельта метода в БД не попадает: цену поднимают только конкуренты
  (10.00 + 3 x 1.00 = 13.00, version = 3 при maxAttempts = 3).
- Стартовый код:

```java
    /**
     * Bounded retry, когда «горячая» строка не даётся:
     * <ul>
     *   <li>{@code attempts} (Long) — сделано ровно maxAttempts
     *       попыток, больше метод не пробует;</li>
     *   <li>{@code succeeded} (Boolean) — закоммитилась ли хотя бы
     *       одна попытка (ожидается false: конкурент быстрее каждой);</li>
     *   <li>{@code exhausted} (Boolean) — лимит попыток истощён;</li>
     *   <li>{@code finalPrice} (BigDecimal) — итоговая цена: только
     *       конкурентные +1.00, дельта метода не попала;</li>
     *   <li>{@code finalVersion} (Long) — version поднята каждым
     *       конкурентом (maxAttempts раз).</li>
     * </ul>
     */
    public Map<String, Object> boundedRetryReport(Long id, int maxAttempts,
                                                  BigDecimal delta) {
        // TODO: цикл 1..maxAttempts: конкурент (своя tx, +1.00)
        //       раньше/в окне попытки; попытка (своя tx, +delta)
        //       конфликтует; счётчик; после цикла отчёт
        //       exhausted = (сucceeded == false и лимит исчерпан).
        throw new UnsupportedOperationException("TASK-04");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t39.TASK04Test#retryStopsAtMaxAttempts
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт: `attempts = 3`, `succeeded = false`, `exhausted = true`,
    `finalPrice = 13.00`, `finalVersion = 3`;
  - в БД (native-SELECT) `price = 13.00`, `version = 3`;
  - метод завершился отчётом, а не исключением.
- Подсказка (не решение):
  - конфликт нужен на commit попытки: конкурент должен закоммитить
    МЕЖДУ загрузкой и flush попыток (или попытка работает от
    устаревшей копии, а конкурент обгоняет её до commit);
  - истощение — нормальный исход bounded retry, а не сбой: данные
    при этом не повреждены.
