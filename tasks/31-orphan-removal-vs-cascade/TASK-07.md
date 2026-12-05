# Задание 07. orphanRemoval: clear() — все дети удалены

- Тема: orphanRemoval vs cascade = REMOVE
- Difficulty: 7/10
- Что нужно сделать:
  1. Добавьте в `OrphanCascadeService` метод `clearOrphanCollection`.
  2. Реализуйте `clearOrphanCollection(parentName, childrenCount)`:
     - tx1: создайте `OrphanParent` с именем `parentName` и
       `childrenCount` детьми (детей добавьте в коллекцию до
       `em.persist(родитель)`);
     - tx2: `em.find` родителя и `getChildren().clear()` (на детях
       `em.remove` **не вызывайте**); commit.
     - Верните `Object[]{parentId, childrenBefore, childrenLeftInDb,
       parentStillInDb}` (Long, Integer/Long, Integer/Long, Boolean).
  Тест (n = 3) перехватывает SQL вокруг вызова и проверяет:
  childrenLeftInDb == 0, parentStillInDb == true; в SQL ровно n
  `delete from orphan_children` (по одному на каждого сироту), 0
  `delete from orphan_parents` (родитель жив), 0
  `update orphan_children` (без обнуления FK — только DELETE); в БД
  родителя нет ни одного ребёнка, сам родитель на месте.
- Стартовый код (добавить в `OrphanCascadeService`):

```java
    /**
     * Тема 31, задание 07: tx1 — OrphanParent (parentName) с
     * childrenCount детьми; tx2 — getChildren().clear(), на детях
     * em.remove не вызывать.
     * Вернуть Object[]{parentId, childrenBefore, childrenLeftInDb,
     * parentStillInDb}.
     */
    public Object[] clearOrphanCollection(String parentName, int childrenCount) {
        // TODO: тема 31, задание 07
        throw new UnsupportedOperationException("TASK-07");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t31.TASK07Test#orphanRemovalDeletesAllChildrenOnClear
```

- Критерий приёмки:
  - тест зелёный;
  - childrenLeftInDb == 0, parentStillInDb == true;
  - в перехваченном SQL ровно n DELETE детей, 0 DELETE родителя,
    0 UPDATE;
  - в БД родитель жив с «пустой» коллекцией.
- Подсказка (не решение):
  `clear()` — это удаление ВСЕХ элементов из коллекции: каждый
  становится сиротой за один flush, и каждый получает свой DELETE.
