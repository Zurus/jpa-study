# Задание 10. Сводный риск-отчёт soft delete

- Тема: Soft delete
- Difficulty: 10/10
- Что нужно сделать:
  Добавьте в `SoftDeleteService` метод задания — сводный отчёт,
  прогоняющий по одному семейству записей все эффекты темы:
  создание, логические удаления, блокировку unique-title,
  «исчезновение» из persistence context и физический DELETE.

  Конventions метода (тест проверяет именно их):
  - создаются записи с title `T27-10-r1` … `T27-10-r{n}` (body
    произвольный) — всего n;
  - логически удаляются (em.remove) первые `n/2` записей
    (целочисленное деление) И последняя `T27-10-r{n}`;
  - для последней записи фиксируется: находит ли повторный `find`
    в той же транзакции после `em.remove` и видит ли её
    репозиторий после commit;
  - делается попытка заново занять title `T27-10-r1`
    (persist + flush в транзакции, при исключении — откат);
  - физически (native DELETE) удаляется ровно одна строка —
    запись `T27-10-r1`;
  - отсчёт по семейству: JPQL count и native count по шаблону
    `T27-10-r%` (обе выборки — по строкам семейства; запись
    `T27-10-outside` и прочее не считается).
- Стартовый код:

```java
    /**
     * Сводный риск-отчёт по семейству записей T27-10-r*:
     * <ul>
     *   <li>{@code created} (Integer) — сколько записей создано (= n);</li>
     *   <li>{@code logicallyDeleted} (Integer) — сколько логически
     *       удалено (первые n/2 плюс последняя);</li>
     *   <li>{@code hardDeletedRows} (Integer) — сколько строк затронул
     *       финальный native DELETE;</li>
     *   <li>{@code reuseBlocked} (Boolean) — попытка заново занять
     *       title T27-10-r1 завершилась исключением (true);</li>
     *   <li>{@code visibleInSameTx} (Boolean) — повторный find последней
     *       записи в той же транзакции после em.remove её находит;</li>
     *   <li>{@code goneFromRepository} (Boolean) — репозиторий
     *       последнюю запись после commit не видит;</li>
     *   <li>{@code activeByJpql} (Long) — активных записей семейства
     *       по мнению JPA (JPQL count, шаблон T27-10-r%);</li>
     *   <li>{@code allByNative} (Long) — физических строк семейства
     *       в БД (native count, шаблон T27-10-r%).</li>
     * </ul>
     */
    public Map<String, Object> softDeleteRiskReport(int n) {
        // фазы: создание -> логические удаления -> контроль PC
        // -> попытка реюза title -> физический DELETE -> отсчёт
        throw new UnsupportedOperationException("TASK-10");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t27.TASK10Test#softDeleteRiskReport
```

- Критерий приёмки:
  - тест зелёный;
  - при n = 6 отчёт: `created = 6`, `logicallyDeleted = 4`,
    `hardDeletedRows = 1`, `reuseBlocked = true`,
    `visibleInSameTx = false`, `goneFromRepository = true`,
    `activeByJpql = 2`, `allByNative = 5`;
  - в БД в семействе `T27-10-r%` физически 5 строк, из них 3 с
    deleted = true (r2, r3, r6; r1 уже стёрта физически); JPA видит
    ровно 2 активные;
  - запись вне семейства (`T27-10-outside`) не попала ни в одну
    фазу и не изменена.
- Подсказка (не решение):
  - это не новая механика, а сборка эффектов заданий 01–09 в один
    сценарий;
  - порядок фаз важен: попытка реюза title выполняется, пока
    строка `T27-10-r1` ещё существует (до финального DELETE);
  - все «свои» действия — каждая в своей транзакции.
