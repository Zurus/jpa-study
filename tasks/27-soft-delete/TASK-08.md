# Задание 08. Стоимость bulk-удаления: N UPDATE вместо одного DELETE

- Тема: Soft delete
- Difficulty: 8/10
- Что нужно сделать:
  Добавьте в `SoftDeleteService` метод задания. Метод «массово»
  логически удаляет ВСЕ активные заметки, title которых начинается
  с переданного LIKE-шаблона: находит их JPQL-запросом и удаляет
  каждую через `em.remove`. Возвращает число «удалённых» записей.
- Стартовый код:

```java
    /**
     * «Массовое» логическое удаление: находит все активные заметки,
     * title которых соответствует LIKE-шабону prefix (шаблон уже
     * содержит %), и удаляет каждую em.remove в одной транзакции.
     * Возвращает число «удалённых» записей.
     */
    public int bulkSoftDeleteByTitlePrefix(String prefix) {
        // в одной транзакции:
        // 1) JPQL select всех активных Memo с title LIKE prefix
        // 2) em.remove для каждой
        // 3) return размер списка
        throw new UnsupportedOperationException("TASK-08");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t27.TASK08Test#bulkSoftDeleteIsNUpdatesNotBulkDelete
```

- Критерий приёмки:
  - тест зелёный;
  - при 5 записях под шаблоном: метод возвращает 5;
  - в перехваченном `SqlCapture` ровно 5 выражений `UPDATE memos ...`
    и 0 выражений `DELETE FROM memos`;
  - все 5 строк в БД с deleted = true, чужие записи не тронуты.
- Подсказка (не решение):
  - soft delete «не умеет» bulk: каждый `em.remove` — отдельный
    сущностный UPDATE;
  - выборка JPQL при этом уже не вернёт удалённые — `@Where`
    подставится в её WHERE тоже.
