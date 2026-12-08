# Задание 07. Альтернативная стратегия: soft delete с освобождением email

- Тема: Soft delete и уникальные ограничения
- Difficulty: 7/10
- Что нужно сделать:
  Добавьте в `SoftDeleteUniqueService` метод задания — альтернативная
  стратегия уникальности «среди активных»: при логическом удалении
  пользователя его `email` ОБНУЛЯТЬ (NULL). NULL-значения не
  конфликтуют между собой в UNIQUE-колонке, поэтому значение email
  освобождается: сразу после soft delete можно создать нового
  пользователя с тем же email (с новым username).
- Стартовый код:

```java
    /**
     * Soft delete с освобождением email + повторное использование
     * значения:
     * <ul>
     *   <li>{@code emailReleased} (Boolean) — email освобождён:
     *       новый пользователь с этим email успешно создан;</li>
     *   <li>{@code oldId} (Long) — id логически удалённой строки
     *       (она физически остаётся в таблице);</li>
     *   <li>{@code oldEmailAfterDelete} (String или null) — email
     *       на удалённой строке после soft delete (ожидается null);</li>
     *   <li>{@code newId} (Long) — id созданного нового
     *       пользователя с тем же email;</li>
     *   <li>{@code activeByEmail} (Long) — активных с таким email
     *       после операции;</li>
     *   <li>{@code deletedByEmail} (Long) — логически удалённых с
     *       таким email после операции (у удалённой строки email =
     *       NULL, поэтому 0).</li>
     * </ul>
     */
    public Map<String, Object> softDeleteReleasingEmailReport(String email, String newUsername) {
        // 1) в транзакции: активный пользователь с email ->
        //    deleted = true И email = null;
        // 2) в транзакции: новый User(email, newUsername);
        // 3) отчёт (состояние — по физическим строкам).
        throw new UnsupportedOperationException("TASK-07");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t38.TASK07Test#softDeleteReleasingEmailFreesValue
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт: `emailReleased = true`, `oldId` — id старой строки,
    `oldEmailAfterDelete = null`, `newId` != `oldId`,
    `activeByEmail = 1`, `deletedByEmail = 0`;
  - в БД две строки: старая (тот же id, `deleted = true`,
    `email = NULL`) и новая (активная, с тем же email).
- Подсказка (не решение):
  - именно для этой стратегии колонка `email` объявлена nullable —
    стандартный SQL позволяет несколько NULL в UNIQUE-колонке.
