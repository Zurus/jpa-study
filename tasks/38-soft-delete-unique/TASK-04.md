# Задание 04. Поиск только активного User по email

- Тема: Soft delete и уникальные ограничения
- Difficulty: 4/10
- Что нужно сделать:
  Добавьте в `SoftDeleteUniqueService` метод задания: отчёт о
  поиске пользователя по email, возвращающий только АКТИВНЫЕ
  записи. На сущности `User` нет `@Where`, поэтому
  `userRepository.findByEmail` видит и логически удалённые строки —
  фильтр по флагу `deleted` делает сервис.
- Стартовый код:

```java
    /**
     * Поиск по email с учётом soft delete:
     * <ul>
     *   <li>{@code activeId} (Long или null) — id активного
     *       (deleted = false) пользователя с таким email, null если
     *       активного нет;</li>
     *   <li>{@code activeCount} (Long) — число активных с таким
     *       email (0 или 1);</li>
     *   <li>{@code totalRowsByEmail} (Long) — число ВСЕХ физических
     *       строк с таким email (активные + удалённые).</li>
     * </ul>
     */
    public Map<String, Object> findActiveByEmailReport(String email) {
        // 1) взять все строки по email (finder видит и удалённые);
        // 2) отфильтровать deleted = false;
        // 3) собрать отчёт (activeId может быть null).
        throw new UnsupportedOperationException("TASK-04");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t38.TASK04Test#findActiveByEmailReturnsOnlyActiveUsers
```

- Критерий приёмки:
  - тест зелёный;
  - для email удалённого пользователя: `activeId = null`,
    `activeCount = 0`, `totalRowsByEmail = 1`;
  - для email активного пользователя: `activeId` = его id,
    `activeCount = 1`, `totalRowsByEmail = 1`.
- Подсказка (не решение):
  - «физических строк» можно узнать длиной результата того же
    findera (без фильтра по флагу) — `@Where` в native- и
    JPA-выборках на эту сущность не подставляется.
