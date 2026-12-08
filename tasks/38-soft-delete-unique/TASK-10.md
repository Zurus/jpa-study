# Задание 10. Ловушка: уникальное значение занято удалённой записью

- Тема: Soft delete и уникальные ограничения
- Difficulty: 10/10
- Что нужно сделать:
  Добавьте в `SoftDeleteUniqueService` метод-финал. Фикстура
  (создаёт тест): пользователь логически удалён обычным
  `softDeleteByEmail` (задание 01) — email по-прежнему ЗАНЯТ его
  строкой. Метод: (1) диагностика — email «свободен» по активным
  записям, но занят логически удалённой строкой; (2) попытка создать
  нового пользователя с этим email (новый username) — она должна
  быть заблокирована UNIQUE; (3) корректное разрешение в мире
  soft delete — ВОССТАНОВИТЬ старую запись (restore), а не
  создавать дубль.
- Стартовый код:

```java
    /**
     * Ловушка «значение занято удалённой записью» + разрешение:
     * <ul>
     *   <li>{@code occupiedByDeleted} (Boolean) — активных с email
     *       нет, а логически удалённая строка с ним есть;</li>
     *   <li>{@code newUserCreated} (Boolean) — новый пользователь
     *       с этим email НЕ создан (UNIQUE заблокировал);</li>
     *   <li>{@code restored} (Boolean) — удалённая строка
     *       восстановлена (deleted = false);</li>
     *   <li>{@code restoredId} (Long) — id восстановленной строки;</li>
     *   <li>{@code emailPreserved} (Boolean) — email восстановленной
     *       строки не изменился;</li>
     *   <li>{@code activeByEmailAfter} (Long) — активных с таким
     *       email после разрешения.</li>
     * </ul>
     */
    public Map<String, Object> emailTrapReport(String email, String newUsername) {
        // 1) диагностика: активные/удалённые по email (физические
        //    строки);
        // 2) попытка создать дубль (отдельная транзакция,
        //    нарушение перехватывается, откат);
        // 3) restore удалённой строки (deleted = false, email
        //    сохранить);
        // 4) отчёт.
        throw new UnsupportedOperationException("TASK-10");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t38.TASK10Test#valueOccupiedByDeletedRowIsResolvedByRestore
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт: `occupiedByDeleted = true`, `newUserCreated = false`,
    `restored = true`, `restoredId` — id исходной строки,
    `emailPreserved = true`, `activeByEmailAfter = 1`;
  - в БД ровно одна строка с этим email — восстановленная старая
    (тот же id, `deleted = false`), дубль не появился.
- Подсказка (не решение):
  - «свободен по активным, занят по физическим» — классический
    признак ловушки; два законных способа освободить значение —
  restore (тут) или освобождение значения при удалении
  (задания 07–08), дубль же создать нельзя при любом из них.
