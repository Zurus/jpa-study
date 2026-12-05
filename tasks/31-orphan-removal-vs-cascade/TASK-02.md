# Задание 02. cascade = REMOVE: вынимание из коллекции — ни одного DELETE

- Тема: orphanRemoval vs cascade = REMOVE
- Difficulty: 2/10
- Что нужно сделать:
  1. Добавьте в `OrphanCascadeService` (создан в задании 01) метод
     `removeChildFromCascadeCollection`.
  2. Реализуйте `removeChildFromCascadeCollection(parentName,
     childName)`:
     - tx1: создайте `CascadeParent` с именем `parentName` и двумя
       детьми: `childName` и `childName + "-sibling"`; детей
       персистите **явно** (`em.persist`) — cascade = REMOVE не
       персистит; зафиксируйте id ребёнка `childName`;
     - tx2: `em.find` родителя, выньте из его коллекции ребёнка
       `childName` (без `em.remove` на нём); commit.
     - Верните `Object[]{childId, childStillInDb}` (Long, Boolean) —
       id вынутого ребёнка и есть ли его строка в БД после commit.
  Тест перехватывает SQL вокруг вызова и проверяет: childId != null;
  childStillInDb == **true**; в SQL 0 `delete from cascade_children`
  (cascade = REMOVE не реагирует на изменение коллекции), 0
  `update cascade_children` (FK не обнуляется), 0
  `delete from cascade_parents` (родитель жив); в БД строка ребёнка
  на месте, её `parent_id` по-прежнему указывает на родителя.
- Стартовый код (добавить в `OrphanCascadeService`):

```java
    /**
     * Тема 31, задание 02: tx1 — CascadeParent (parentName) с двумя
     * детьми (childName, childName + "-sibling"), persist детей
     * явный; tx2 — вынуть из коллекции ребёнка childName (без
     * em.remove).
     * Вернуть Object[]{childId, childStillInDb}.
     */
    public Object[] removeChildFromCascadeCollection(String parentName, String childName) {
        // TODO: тема 31, задание 02
        throw new UnsupportedOperationException("TASK-02");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t31.TASK02Test#cascadeRemoveDoesNotDeleteChildRemovedFromCollection
```

- Критерий приёмки:
  - тест зелёный;
  - childStillInDb == true, childId != null;
  - в перехваченном SQL ни одного DELETE и ни одного UPDATE;
  - в БД `parent_id` вынутого ребёнка не изменился (FK цела).
- Подсказка (не решение):
  cascade = REMOVE распространяет только операцию `remove`, а
  «вынули элемент из коллекции» — это изменение коллекции, не remove:
  Hibernate просто не делает с БД ничего.
