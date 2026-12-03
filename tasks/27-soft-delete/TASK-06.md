# Задание 06. Уникальность: удалённая строка занимает title

- Тема: Soft delete
- Difficulty: 6/10
- Что нужно сделать:
  Добавьте в `SoftDeleteService` метод задания. Метод показывает
  главный практический риск soft delete: строка с
  `deleted = true` продолжает занимать значение unique-колонки
  `title`. Метод пытается сохранить новую заметку с этим же title
  и составляет отчёт.
- Стартовый код:

```java
    /**
     * Попытка заново занять unique-title, который «свободен»
     * по мнению JPA, но занят логически удалённой строкой:
     * <ul>
     *   <li>{@code reuseAllowed} (Boolean) — удалось ли в одной
     *       транзакции persist + flush новую заметку с таким title
     *       (исключение перехватывается, транзакция откатывается);</li>
     *   <li>{@code activeWithTitle} (Long) — число активных записей
     *       с этим title по мнению JPA (JPQL count);</li>
     *   <li>{@code allWithTitle} (Long) — число всех физических строк
     *       с этим title в БД (native count).</li>
     * </ul>
     */
    public Map<String, Object> titleReuseReport(String title) {
        // 1) транзакция: try { persist(new Memo(title, ...)); flush(); }
        //    catch (исключение) -> откат
        // 2) после: JPQL count по title и native count по title
        throw new UnsupportedOperationException("TASK-06");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t27.TASK06Test#softDeletedTitleBlocksReuse
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт: `reuseAllowed = false`, `activeWithTitle = 0`,
    `allWithTitle = 1`;
  - в БД по-прежнему ровно одна строка с этим title (удалённая);
  - новая строка не появилась (откат сработал).
- Подсказка (не решение):
  - уникальное ограничение проверяет СУБД по физическим строкам —
    о флаге deleted оно ничего не знает;
  - тип исключения зависит от того, где он «выстрелил» (flush внутри
    транзакции или commit) — важно, что он произошёл, и что
    повторная попытка будет блокирована снова.
