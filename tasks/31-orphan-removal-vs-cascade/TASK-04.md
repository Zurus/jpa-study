# Задание 04. cascade = REMOVE: em.remove(родитель) — дети удалены

- Тема: orphanRemoval vs cascade = REMOVE
- Difficulty: 4/10
- Что нужно сделать:
  1. Добавьте в `OrphanCascadeService` метод `removeCascadeParent`.
  2. Реализуйте `removeCascadeParent(parentName, childrenCount)`:
     - tx1: создайте `CascadeParent` с именем `parentName` и
       `childrenCount` детьми (persist детей явный — cascade = REMOVE
       не персистит);
     - tx2: `em.find` родителя и `em.remove(родитель)`; commit.
     - Верните `Object[]{parentId, childrenBefore, childrenLeftInDb,
       parentStillInDb}` (Long, Integer/Long, Integer/Long, Boolean).
  Тест (n = 2) перехватывает SQL вокруг вызова и проверяет:
  childrenLeftInDb == 0, parentStillInDb == false; в SQL ровно n
  `delete from cascade_children` (каждый ребёнок — свой DELETE,
  каскад операции remove) и ровно один `delete from cascade_parents`;
  в БД ни родителя, ни его детей нет.
  Контраст с заданием 02: на ИЗМЕНЕНИЕ коллекции cascade = REMOVE не
  реагирует, а на REMOVE родителя — реагирует.
- Стартовый код (добавить в `OrphanCascadeService`):

```java
    /**
     * Тема 31, задание 04: tx1 — CascadeParent (parentName) с
     * childrenCount детьми (persist явный); tx2 — em.remove(родитель).
     * Вернуть Object[]{parentId, childrenBefore, childrenLeftInDb,
     * parentStillInDb}.
     */
    public Object[] removeCascadeParent(String parentName, int childrenCount) {
        // TODO: тема 31, задание 04
        throw new UnsupportedOperationException("TASK-04");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t31.TASK04Test#cascadeRemoveDeletesChildrenOnParentRemoval
```

- Критерий приёмки:
  - тест зелёный;
  - childrenLeftInDb == 0, parentStillInDb == false;
  - в перехваченном SQL n `delete from cascade_children` + 1
    `delete from cascade_parents`;
  - в маппинге `CascadeParent.children` нет orphanRemoval — DELETE
    детей даёт именно каскад операции remove.
- Подсказка (не решение):
  `em.remove(родитель)` — это операция remove; cascade = REMOVE
  распространяет её на элементы коллекции, и каждый ребёнок проходит
  полный цикл удаления (включая orphan-проверки — она здесь не
  нужна, но не мешает).
