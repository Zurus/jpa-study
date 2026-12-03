# Задание 07. Устаревшая (detached) копия и внешний soft delete

- Тема: Soft delete
- Difficulty: 7/10
- Что нужно сделать:
  Добавьте в `SoftDeleteService` метод задания. Метод моделирует
  «устаревшую» копию: запись загружается в первой транзакции
  (после commit становится detached), затем внешний процесс
  (native UPDATE) логически удаляет строку, и после этого вторая
  транзакция пытается «удалить» старую копию через `em.remove`.
- Стартовый код:

```java
    /**
     * Сценарий устаревшей копии для записи с указанным id:
     * <ul>
     *   <li>{@code detachedLoaded} (Boolean) — запись загрузилась в
     *       первой транзакции (managed) и после commit стала detached;</li>
     *   <li>{@code externallySoftDeleted} (Boolean) — внешний процесс
     *       (native UPDATE deleted = true по id) затронул строку;</li>
     *   <li>{@code removeExceptionClass} (String) — имя класса
     *       исключения, брошенного em.remove(detached-копии) во второй
     *       транзакции (null, если исключения не было);</li>
     *   <li>{@code stillPhysicallyPresent} (Boolean) — существует ли
     *       физическая строка в БД после всех операций.</li>
     * </ul>
     */
    public Map<String, Object> detachedRemoveReport(long id) {
        // 1) tx: em.find(id) -> инстанция станет detached после commit
        // 2) tx: native UPDATE memos SET deleted = true WHERE id = ?
        // 3) tx: try { em.remove(старая копия) } catch -> имя класса
        // 4) проверка наличия физической строки в БД
        throw new UnsupportedOperationException("TASK-07");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t27.TASK07Test#detachedRemoveOfStaleCopyFails
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт: `detachedLoaded = true`, `externallySoftDeleted = true`,
    `removeExceptionClass = "java.lang.IllegalArgumentException"`,
    `stillPhysicallyPresent = true`;
  - после метода строка в БД существует с deleted = true.
- Подсказка (не решение):
  - `em.remove` принимает только managed-инстанции — для detached
    он не делает даже попытки «догрузить»;
  - это не ошибка soft delete как таковая, а пересечение двух
    привычных правил: detached не удаляется, а физическая строка —
    осталась;
  - ловите исключение ВНЕ вызова транзакции (try вокруг tx.execute):
    сбой внутри транзакции помечает её rollback-only, и commit
    упадёт с UnexpectedRollbackException, даже если исключение
    перехвачено.
