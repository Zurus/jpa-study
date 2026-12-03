# Задание 04. Восстановление (restore) soft-deleted записи

- Тема: Soft delete
- Difficulty: 4/10
- Что нужно сделать:
  Добавьте в `SoftDeleteService` метод задания. Метод «оживляет»
  логически удалённую запись: native UPDATE возвращает `deleted = false`
  по id, после чего запись снова видна всем JPA-запросам.
- Стартовый код:

```java
    /**
     * Восстанавливает логически удалённую запись с указанным id.
     * Возвращает Map:
     * <ul>
     *   <li>{@code restoredRows} (Integer) — число строк, затронутых
     *       native UPDATE deleted = false по id;</li>
     *   <li>{@code nowVisible} (Boolean) — находит ли запись
     *       memoRepository.findById после восстановления;</li>
     *   <li>{@code title} (String) — title найденной записи (null,
     *       если запись не найдена);</li>
     *   <li>{@code deletedFlag} (Boolean) — значение deleted у строки
     *       в БД после восстановления.</li>
     * </ul>
     */
    public Map<String, Object> restoreReport(long id) {
        // 1) в транзакции: native UPDATE memos SET deleted = false WHERE id = ?
        // 2) после commit: nowVisible, title, deletedFlag
        throw new UnsupportedOperationException("TASK-04");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t27.TASK04Test#restoreMakesMemoVisibleAgain
```

- Критерий приёмки:
  - тест зелёный;
  - после `restoreReport`: `restoredRows = 1`, `nowVisible = true`,
    `title` — прежний title, `deletedFlag = false`;
  - id и содержимое записи не изменились — восстановлена именно она.
- Подсказка (не решение):
  - это «обратный» UPDATE — то же выражение, что и в `@SQLDelete`,
    только с другим значением флага;
  - после `deleted = false` запись автоматически попадает под
    условие `@Where` — дополнительных «догрузов» не нужно.
