# Задание 06. Restore при существующем активном User с тем же email

- Тема: Soft delete и уникальные ограничения
- Difficulty: 6/10
- Что нужно сделать:
  Добавьте в `SoftDeleteUniqueService` метод задания: восстановление
  пользователя по id с возвратом «исторического» email. email
  удалённой строки мог быть освобождён ранее (обнулён — см. задание
  07), и новое значение могло быть занято АКТИВНЫМ пользователем.
  Метод обязан: вернуть строку в активное состояние (`deleted =
  false`) и вернуть `originalEmail` строке, только если это значение
  сейчас СВОБОДНО (нет активного пользователя с таким email);
  иначе — зафиксировать конфликт и оставить email строки как есть.
- Стартовый код:

```java
    /**
     * Восстановление по id с проверкой занятости «исторического» email:
     * <ul>
     *   <li>{@code restored} (Boolean) — строка с таким id помечена
     *       deleted = false;</li>
     *   <li>{@code id} (Long) — id восстановленной строки;</li>
     *   <li>{@code emailRestored} (Boolean) — originalEmail
     *       присвоен строке (значение было свободно);</li>
     *   <li>{@code emailConflict} (Boolean) — originalEmail занят
     *       активным пользователем, присваивать нельзя;</li>
     *   <li>{@code activeByEmail} (Long) — число активных
     *       пользователей с originalEmail после восстановления.</li>
     * </ul>
     */
    public Map<String, Object> restoreReport(long id, String originalEmail) {
        // 1) в транзакции em.find(id) (удалённые видит — @Where нет),
        //    deleted = false;
        // 2) проверить, нет ли АКТИВНОГО пользователя с originalEmail;
        // 3) если свободен — присвоить originalEmail строке,
        //    иначе emailConflict = true и email не трогать;
        // 4) отчёт.
        throw new UnsupportedOperationException("TASK-06");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t38.TASK06Test#restoreWithActiveUserHoldingSameEmail
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт: `restored = true`, `id` — id восстановленной строки,
    `emailRestored = false`, `emailConflict = true`,
    `activeByEmail = 1`;
  - в БД: восстановленная строка активна, её email остался NULL;
    активный пользователь, занявший email, не затронут (свои email
    и id сохранены).
- Подсказка (не решение):
  - «занят» — значит: существует строка с `deleted = false` и таким
    email; сравнивать значения по физическим строкам (native-SELECT
    или фильтр над finder'ом), а не по «видимости» JPA.
