# Задание 05. Restore логически удалённого User

- Тема: Soft delete и уникальные ограничения
- Difficulty: 5/10
- Что нужно сделать:
  Добавьте в `SoftDeleteUniqueService` метод задания: восстановить
  (restore) логически удалённого пользователя по email — установить
  `deleted = false` на существующей строке (UPDATE, а не создание
  новой записи). Данные строки (email, username) не меняются.
- Стартовый код:

```java
    /**
     * Восстановление логически удалённого пользователя по email:
     * <ul>
     *   <li>{@code restored} (Boolean) — восстановлена ли строка
     *       (найдена удалённая с таким email и помечена
     *       deleted = false);</li>
     *   <li>{@code id} (Long) — id восстановленной строки;</li>
     *   <li>{@code deleted} (Boolean) — значение флага после
     *       восстановления;</li>
     *   <li>{@code email} (String) — email восстановленной строки
     *       (не должен меняться);</li>
     *   <li>{@code activeByEmail} (Long) — число активных
     *       пользователей с таким email после восстановления.</li>
     * </ul>
     */
    public Map<String, Object> restoreByEmailReport(String email) {
        // 1) в транзакции найти строку с таким email, у которой
        //    deleted = true (finder видит удалённые — @Where нет);
        // 2) установить deleted = false, сохранить;
        // 3) отчёт.
        throw new UnsupportedOperationException("TASK-05");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t38.TASK05Test#restoreReturnsRowToActiveState
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт: `restored = true`, `id` — id исходной строки,
    `deleted = false`, `email` сохранён, `activeByEmail = 1`;
  - в БД та же строка (тот же id) с `deleted = false`, email не
    потерян; новой строки с этим email нет.
- Подсказка (не решение):
  - restore — это обратный UPDATE того же UPDATE, что сделал
    `softDeleteByEmail`; id и все поля сохраняются — строка не
    пересоздаётся.
