# Задание 03. Обычный UNIQUE-констрейнт и soft-deleted запись

- Тема: Soft delete и уникальные ограничения
- Difficulty: 3/10
- Что нужно сделать:
  Добавьте в `SoftDeleteUniqueService` метод задания, показывающий
  охват обычного UNIQUE-констрейнта: дубль email блокируется (а)
  пока оригинальный пользователь АКТИВЕН — то есть ограничение
  действует и среди живых строк, без всякого soft delete; и (б)
  после soft delete — уже против логически удалённой строки. Метод
  проходит оба этапа (второй дубль — с другим username) и
  составляет отчёт по обоим; обе попытки создания откатываются.
- Стартовый код:

```java
    /**
     * Охват обычного UNIQUE по email:
     * <ul>
     *   <li>{@code activeDuplicateBlocked} (Boolean) — второй
     *       АКТИВНЫЙ пользователь с тем же email (другой username)
     *       не создался, пока оригинал жив;</li>
     *   <li>{@code deletedDuplicateBlocked} (Boolean) — после
     *       soft delete оригинала дубль по-прежнему не создался
     *       (строку занимает уже удалённая запись);</li>
     *   <li>{@code activeByEmail} (Long) — активных с этим email в
     *       конце сценария (после soft delete оригинала);</li>
     *   <li>{@code deletedByEmail} (Long) — логически удалённых с
     *       этим email в конце сценария.</li>
     * </ul>
     */
    public Map<String, Object> uniquenessScopeReport(String email, String secondUsername) {
        // 1) попытка создать дубль email, пока оригинал активен ->
        //    блокируется (отдельная транзакция, откат);
        // 2) soft delete оригинала (своим методом softDeleteByEmail);
        // 3) повторная попытка -> блокируется удалённой строкой;
        // 4) подсчёт активных/удалённых по email.
        throw new UnsupportedOperationException("TASK-03");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t38.TASK03Test#uniqueConstraintCoversAllPhysicalRows
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт: `activeDuplicateBlocked = true`,
    `deletedDuplicateBlocked = true`, `activeByEmail = 0`,
    `deletedByEmail = 1`;
  - в БД ровно одна физическая строка с этим email (удалённая).
- Подсказка (не решение):
  - у обычного UNIQUE нет «условной» части (только среди активных) —
    такая семантика достижима только изменением данных (задания 07–08)
    или служебными индексами, которых в H2 нет.
