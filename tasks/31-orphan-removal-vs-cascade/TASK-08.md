# Задание 08. cascade = REMOVE: clear() — ни одного DML

- Тема: orphanRemoval vs cascade = REMOVE
- Difficulty: 8/10
- Что нужно сделать:
  1. Добавьте в `OrphanCascadeService` метод `clearCascadeCollection`.
  2. Реализуйте `clearCascadeCollection(parentName, childrenCount)`:
     - tx1: создайте `CascadeParent` с именем `parentName` и
       `childrenCount` детьми (persist детей явный — cascade = REMOVE
       не персистит);
     - tx2: `em.find` родителя и `getChildren().clear()`; commit.
     - Верните `Object[]{parentId, childrenBefore, childrenLeftInDb,
       parentStillInDb}` (Long, Integer/Long, Integer/Long, Boolean).
  Тест (n = 3) перехватывает SQL вокруг вызова и проверяет:
  childrenLeftInDb == **n**, parentStillInDb == true; в SQL 0
  `delete from cascade_children` (orphan-обработки нет), 0
  `update cascade_children` (FK не обнуляется), 0
  `delete from cascade_parents` (родитель жив); в БД все n строк детей
  на месте со старым parent_id — «пустая» коллекция существует только
  в памяти.
- Стартовый код (добавить в `OrphanCascadeService`):

```java
    /**
     * Тема 31, задание 08: tx1 — CascadeParent (parentName) с
     * childrenCount детьми (persist явный); tx2 —
     * getChildren().clear().
     * Вернуть Object[]{parentId, childrenBefore, childrenLeftInDb,
     * parentStillInDb}.
     */
    public Object[] clearCascadeCollection(String parentName, int childrenCount) {
        // TODO: тема 31, задание 08
        throw new UnsupportedOperationException("TASK-08");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t31.TASK08Test#cascadeRemoveKeepsAllChildrenOnClear
```

- Критерий приёмки:
  - тест зелёный;
  - childrenLeftInDb == n, parentStillInDb == true;
  - в перехваченном SQL ни одного DELETE и ни одного UPDATE в tx2;
  - в БД все дети привязаны к родителю (parent_id не изменился).
- Подсказка (не решение):
  без orphanRemoval Hibernate не «видит» сирот вообще: изменение
  inverse-коллекции не влечёт DML по детям, и commit не трогает БД.
