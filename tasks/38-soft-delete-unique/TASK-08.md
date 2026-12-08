# Задание 08. Soft delete и уникальный username (tombstone)

- Тема: Soft delete и уникальные ограничения
- Difficulty: 8/10
- Что нужно сделать:
  Добавьте в `SoftDeleteUniqueService` метод задания: та же
  альтернативная стратегия, но для `username` — колонка NOT NULL,
  NULL-обнуление неприменимо. При логическом удалении пользователя
  его `username` заменить уникальным «надгробием» (tombstone) —
  значением, гарантированно отличным от оригинального и уникальным
  для этой строки (формат выбираете сами, например, связанный с id
  строки). Оригинальный username освобождается: метод создаёт
  нового пользователя, который занимает ОРГИНАЛЬНЫЙ username
  (с новым, ранее не использованным email — его передаёт вызывающий).
- Стартовый код:

```java
    /**
     * Soft delete с освобождением username (tombstone-замена):
     * <ul>
     *   <li>{@code usernameReleased} (Boolean) — оригинальный
     *       username освобождён: новый пользователь с ним создан;</li>
     *   <li>{@code oldUsernameChanged} (Boolean) — username на
     *       удалённой строке заменён (отличается от оригинального,
     *       не null);</li>
     *   <li>{@code oldId} (Long) — id логически удалённой строки;</li>
     *   <li>{@code newId} (Long) — id нового пользователя, занявшего
     *       оригинальный username;</li>
     *   <li>{@code originalUsernameActive} (Long) — число активных
     *       пользователей с оригинальным username после операции.</li>
     * </ul>
     */
    public Map<String, Object> softDeleteReleasingUsernameReport(
            String username, String newEmail) {
        // 1) в транзакции: активный пользователь с username ->
        //    deleted = true И username = tombstone (уникален,
        //    != оригиналу);
        // 2) в транзакции: новый User(newEmail, username) —
        //    оригинальный username занят новым пользователем;
        // 3) отчёт.
        throw new UnsupportedOperationException("TASK-08");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t38.TASK08Test#softDeleteReleasingUsernameFreesValue
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт: `usernameReleased = true`, `oldUsernameChanged = true`,
    `oldId` — id старой строки, `newId` != `oldId`,
    `originalUsernameActive = 1`;
  - в БД: старая строка `deleted = true` с username, не равным
    оригинальному и не null; новый активный пользователь имеет
    оригинальный username и новый email.
- Подсказка (не решение):
  - tombstone обязан оставаться уникальным и после массовых
    удалений — привяжите его к идентификатору удаляемой строки.
