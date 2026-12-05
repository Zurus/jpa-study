# Задание 03. orphanRemoval: em.remove(родитель) — дети удалены

- Тема: orphanRemoval vs cascade = REMOVE
- Difficulty: 3/10
- Что нужно сделать:
  1. Добавьте в `OrphanCascadeService` метод `removeOrphanParent`.
  2. Реализуйте `removeOrphanParent(parentName, childrenCount)`:
     - tx1: создайте `OrphanParent` с именем `parentName` и
       `childrenCount` детьми (детей добавьте в коллекцию до
       `em.persist(родитель)`);
     - tx2: `em.find` родителя и `em.remove(родитель)` — на детях
       `em.remove` **не вызывайте**; commit.
     - Верните `Object[]{parentId, childrenBefore, childrenLeftInDb,
       parentStillInDb}` (Long, Integer/Long, Integer/Long, Boolean) —
       id родителя, число детей до удаления (из параметра), сколько
       строк детей осталось в БД и есть ли родитель в БД.
  Тест (n = 2) перехватывает SQL вокруг вызова и проверяет:
  childrenLeftInDb == 0, parentStillInDb == false; в SQL ровно n
  `delete from orphan_children` (маппинг БЕЗ cascade = REMOVE — детей
  убил orphan-механизм) и ровно один `delete from orphan_parents`;
  в БД ни родителя, ни его детей нет.
- Стартовый код (добавить в `OrphanCascadeService`):

```java
    /**
     * Тема 31, задание 03: tx1 — OrphanParent (parentName) с
     * childrenCount детьми; tx2 — em.remove(родитель), на детях
     * em.remove не вызывать.
     * Вернуть Object[]{parentId, childrenBefore, childrenLeftInDb,
     * parentStillInDb}.
     */
    public Object[] removeOrphanParent(String parentName, int childrenCount) {
        // TODO: тема 31, задание 03
        throw new UnsupportedOperationException("TASK-03");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t31.TASK03Test#orphanRemovalDeletesChildrenOnParentRemoval
```

- Критерий приёмки:
  - тест зелёный;
  - childrenLeftInDb == 0, parentStillInDb == false;
  - в перехваченном SQL n `delete from orphan_children` + 1
    `delete from orphan_parents`;
  - при этом в маппинге `OrphanParent.children` нет `cascade = REMOVE`
    — DELETE детей вырабатывает orphan-обработка (удаление родителя
    сделало детей сиротами).
- Подсказка (не решение):
  orphanRemoval срабатывает и в этом направлении: если удаляется сам
  родитель, все элементы его коллекции становятся сиротами и
  удаляются при flush — даже без cascade = REMOVE.
