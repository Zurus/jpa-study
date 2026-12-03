# Задание 02. Soft delete — это UPDATE, а не DELETE

- Тема: Soft delete
- Difficulty: 2/10
- Что нужно сделать:
  Добавьте в `SoftDeleteService` метод задания. Метод логически
  удаляет заметку с указанным id (через `em.remove`) и возвращает
  1, если запись была «удалена», или 0, если запись не найдена.
- Стартовый код:

```java
    /**
     * Логически удаляет заметку с указанным id.
     * Возвращает 1, если запись найдена и «удалена» (em.remove),
     * и 0, если активной записи с таким id нет.
     */
    public int softDeleteById(long id) {
        // в одной транзакции: em.find(id); если null -> 0; em.remove -> 1
        throw new UnsupportedOperationException("TASK-02");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t27.TASK02Test#softDeleteIsUpdateNotDelete
```

- Критерий приёмки:
  - тест зелёный;
  - в перехваченном `SqlCapture` за вызов метода ровно 1 выражение
    `UPDATE memos ...` и 0 выражений `DELETE FROM memos`;
  - после вызова строка существует в БД с deleted = true;
  - методы предыдущих заданий не изменены.
- Подсказка (не решение):
  - форма выражения, которое увидит перехват, определяется тем,
    что объявлено в `@SQLDelete`;
  - сам `em.remove` не знает, что «удаление» логическое — это
    делает аннотация.
