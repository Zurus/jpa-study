# Задание 05. orphanRemoval: замена ребёнка — старый удалён, новый вставлен

- Тема: orphanRemoval vs cascade = REMOVE
- Difficulty: 5/10
- Что нужно сделать:
  1. Добавьте в `OrphanCascadeService` метод `replaceChildInOrphanCollection`.
  2. Реализуйте `replaceChildInOrphanCollection(parentName,
     oldChildName, newChildName)`:
     - tx1: создайте `OrphanParent` с именем `parentName` и
       единственным ребёнком `oldChildName`; зафиксируйте его id;
     - tx2: `em.find` родителя, **замените** ребёнка в коллекции:
       выньте `oldChildName` и добавьте нового
       (newChildName, transient) — в одной транзакции, родитель
       остаётся; commit.
     - Верните `Object[]{oldId, newId, oldStillInDb,
       parentHasExactlyOneChild}` (Long, Long, Boolean, Boolean).
  Тест перехватывает SQL вокруг вызова и проверяет: oldId != null,
  newId != null, oldStillInDb == false, parentHasExactlyOneChild ==
  true; в SQL ровно один `delete from orphan_children` (старый —
  сирота), ровно два `insert into orphan_children` (сид tx1 + новый в
  tx2), 0 `delete from orphan_parents`; в БД старого ребёнка нет,
  новый связан FK с родителем, у родителя ровно один ребёнок.
- Стартовый код (добавить в `OrphanCascadeService`):

```java
    /**
     * Тема 31, задание 05: tx1 — OrphanParent (parentName) с
     * единственным ребёнком oldChildName; tx2 — вынуть старый и
     * добавить нового (newChildName, transient).
     * Вернуть Object[]{oldId, newId, oldStillInDb,
     * parentHasExactlyOneChild}.
     */
    public Object[] replaceChildInOrphanCollection(String parentName,
                                                   String oldChildName,
                                                   String newChildName) {
        // TODO: тема 31, задание 05
        throw new UnsupportedOperationException("TASK-05");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t31.TASK05Test#orphanRemovalDeletesReplacedChild
```

- Критерий приёмки:
  - тест зелёный;
  - oldStillInDb == false, newId != null, parentHasExactlyOneChild == true;
  - в перехваченном SQL ровно 1 DELETE (старый) + 2 INSERT (сид + новый);
  - в БД новый ребёнок связан с родителем, старого нет.
- Подсказка (не решение):
  замена = «вынули + добавили» в одной транзакции: вынутый элемент —
  сирота (DELETE при flush), новый transient-элемент — персистится
  через PERSIST в маппинге; родитель при этом не удаляется.
