# Задание 09. Soft delete и уникальный внешний ключ

- Тема: Soft delete и уникальные ограничения
- Difficulty: 9/10
- Что нужно сделать:
  Добавьте в `SoftDeleteUniqueService` метод задания. Фикстура (создаёт
  тест): пользователь с подпиской (`UserSubscription` — колонка
  `user_id` является UNIQUE-внешним ключом: одна подписка на
  пользователя). Метод: (1) логически удалить пользователя по email,
  ОСВОБОДЯ его email (как в задании 07); (2) создать нового
  пользователя с тем же email (новый username); (3) оформить новому
  пользователю подписку с указанным планом. Старая подписка должна
  пережить soft delete «родителя»: её строка и FK сохраняются,
  потому что физическая строка пользователя не стёрта.
- Стартовый код:

```java
    /**
     * Soft delete родителя, имеющего подписку (UNIQUE FK user_id):
     * <ul>
     *   <li>{@code oldSubscriptionSurvives} (Boolean) — строка
     *       старой подписки на месте, её FK указывает на
     *       логически удалённого пользователя;</li>
     *   <li>{@code fkPointsToSoftDeletedUser} (Boolean) — пользователь
     *       по FK старой подписки существует в БД и
     *       deleted = true;</li>
     *   <li>{@code newSubscriptionCreated} (Boolean) — новый
     *       пользователь с тем же email получил свою подписку;</li>
     *   <li>{@code subscriptionsTotal} (Long) — общее число строк
     *       в user_subscriptions по завершении;</li>
     *   <li>{@code uniqueFkOk} (Boolean) — у каждой подписки свой
     *       родитель (уникальное ограничение по user_id
     *       соблюдено).</li>
     * </ul>
     */
    public Map<String, Object> uniqueFkReport(String email, String newUsername, String newPlan) {
        // 1) soft delete пользователя по email с освобождением email
        //    (задание 07);
        // 2) новый User(email, newUsername);
        // 3) подписка нового пользователя (newPlan);
        // 4) отчёт — состояние старых/новых строк по физическим
        //    таблицам users / user_subscriptions.
        throw new UnsupportedOperationException("TASK-09");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t38.TASK09Test#softDeleteKeepsUniqueFkIntegrity
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт: `oldSubscriptionSurvives = true`,
    `fkPointsToSoftDeletedUser = true`, `newSubscriptionCreated = true`,
    `subscriptionsTotal = 2`, `uniqueFkOk = true`;
  - в БД: старая подписка цела (тот же FK — старый пользователь,
    тот же plan), новый пользователь с тем же email активен и
    владелец новой подписки; оба родителя — разные id.
- Подсказка (не решение):
  - soft delete НЕ обрывает чужие FK-ссылки — строка-родитель
    остаётся в таблице, и «уникальность по user_id» не конфликтует:
    у новой подписки другой родитель.
