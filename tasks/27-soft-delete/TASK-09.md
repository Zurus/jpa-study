# Задание 09. Физический DELETE — «лазейка» и предел soft delete

- Тема: Soft delete
- Difficulty: 9/10
- Что нужно сделать:
  Добавьте в `SoftDeleteService` метод задания. Метод показывает,
  чего soft delete дать не может: физическое удаление (native DELETE)
  действительно стирает строку и освобождает уникальное значение
  `title`, после чего новую заметку с этим title можно сохранить.
- Стартовый код:

```java
    /**
     * Физическое удаление «по title» (в теме предполагается, что
     * строк с этим title ровно одна — логически удалённая) и
     * проверка, что title освободился:
     * <ul>
     *   <li>{@code hardDeletedRows} (Integer) — число строк, затронутых
     *       native DELETE ... WHERE title = ?;</li>
     *   <li>{@code titleFreedForReuse} (Boolean) — удалось ли затем
     *       сохранить новую заметку с тем же title.</li>
     * </ul>
     */
    public Map<String, Object> hardDeleteReport(String title) {
        // 1) tx: native DELETE FROM memos WHERE title = ?
        // 2) tx: сохранить новую заметку с тем же title
        //    (успех -> true, исключение -> false)
        throw new UnsupportedOperationException("TASK-09");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t27.TASK09Test#hardDeleteFreesUniqueTitle
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт: `hardDeletedRows = 1`, `titleFreedForReuse = true`;
  - после метода в БД ровно одна строка с этим title — новая,
    активная (deleted = false);
  - контраст с заданием 06: физический DELETE, в отличие от
    логического, освобождает unique-значение.
- Подсказка (не решение):
  - native DELETE идёт «мимо» `@SQLDelete` и `@Where` — это прямой
    SQL к таблице;
  - именно поэтому такой «обход» в production обычно запрещают:
    soft delete только тогда работает, что через него идут ВСЕ
    удаления.
