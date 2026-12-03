# Задание 05. Мёртв для контекста, жив в БД

- Тема: Soft delete
- Difficulty: 5/10
- Что нужно сделать:
  Добавьте в `SoftDeleteService` метод задания. Метод демонстрирует
  контраст soft delete: внутри ОДНОЙ транзакции запись загружается,
  логически удаляется (`em.remove`), а затем за ней снова пытаются
  сделать `find` — и после commit проверяется, что в БД строка жива.
- Стартовый код:

```java
    /**
     * Контраст soft delete по записи с указанным id:
     * <ul>
     *   <li>{@code beforeRemove} (Boolean) — запись нашлась em.find
     *       до удаления;</li>
     *   <li>{@code visibleInSameTx} (Boolean) — находит ли повторный
     *       em.find в ТОЙ ЖЕ транзакции сразу после em.remove;</li>
     *   <li>{@code visibleAfterCommit} (Boolean) — находит ли запись
     *       memoRepository.findById после commit;</li>
     *   <li>{@code rowStillInDatabase} (Boolean) — существует ли
     *       физическая строка в БД (проверка мимо JPA).</li>
     * </ul>
     */
    public Map<String, Object> sameTxVisibilityReport(long id) {
        // 1) в одной транзакции: find -> remove -> find (повторный)
        // 2) после commit: findById и проверка наличия строки в БД
        throw new UnsupportedOperationException("TASK-05");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t27.TASK05Test#removedMemoGoneFromContextButAliveInDatabase
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт: `beforeRemove = true`, `visibleInSameTx = false`,
    `visibleAfterCommit = false`, `rowStillInDatabase = true`;
  - в БД после метода строка существует с deleted = true.
- Подсказка (не решение):
  - после `em.remove` запись помечается удалённой ещё до commit —
    persistence context её «забывает» немедленно;
  - «забыл контекст» не значит «удалила БД» — это два разных слоя.
