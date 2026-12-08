# Задание 02. Новый User с тем же email после soft delete

- Тема: Soft delete и уникальные ограничения
- Difficulty: 2/10
- Что нужно сделать:
  Добавьте в `SoftDeleteUniqueService` метод задания: попытка
  сохранить нового User с email, который уже «занят» логически
  удалённой строкой. Обычный UNIQUE не знает про флаг `deleted` —
  создание должно упасть на нарушении ограничения. Исключение
  перехватывается внутри метода (попытка создания — в отдельной
  транзакции, чтобы откат не портил соединение), метод составляет
  отчёт вместо падения.
- Стартовый код:

```java
    /**
     * Попытка создать нового User с email, занятым логически
     * удалённой строкой:
     * <ul>
     *   <li>{@code created} (Boolean) — удалось ли сохранить нового
     *       пользователя с этим email (ожидается false);</li>
     *   <li>{@code violation} (Boolean) — упёрлись ли в нарушение
     *       UNIQUE-ограничения;</li>
     *   <li>{@code activeByEmail} (Long) — число активных
     *       (deleted = false) пользователей с этим email;</li>
     *   <li>{@code deletedByEmail} (Long) — число логически
     *       удалённых (deleted = true) с этим email.</li>
     * </ul>
     */
    public Map<String, Object> createAfterSoftDeleteReport(String email, String username) {
        // 1) отдельная транзакция: попытка save(new User(email, username)),
        //    нарушение перехватывается -> откат;
        // 2) после: подсчёт активных и удалённых по email.
        throw new UnsupportedOperationException("TASK-02");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t38.TASK02Test#createWithSameEmailAfterSoftDeleteIsBlocked
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт: `created = false`, `violation = true`, `activeByEmail = 0`,
    `deletedByEmail = 1`;
  - в БД по-прежнему ровно одна строка с этим email (удалённая),
    новая не появилась.
- Подсказка (не решение):
  - нарушение может «выстрелить» на flush внутри транзакции или на
    commit — важна сама попытка в изолированной транзакции и отчёт,
    а не конкретный тип исключения (в стеке Spring —
    `DataIntegrityViolationException`).
