# Задание 09. Сравнение при удалении родителя: результат идентичен

- Тема: orphanRemoval vs cascade = REMOVE
- Difficulty: 9/10
- Что нужно сделать:
  1. Добавьте в `OrphanCascadeService` метод `compareParentRemoval`.
  2. Реализуйте `compareParentRemoval(childrenPerParent)`:
     - tx1: создайте `OrphanParent` с именем **"T31-09 ORPHAN"** и
       `CascadeParent` с именем **"T31-09 CASCADE"**, у каждого —
       `childrenPerParent` детей (имена детей — `CHILD-0`, `CHILD-1`,
       …; у CascadeParent persist детей явный);
     - tx2: `em.find` + `em.remove(OrphanParent)`;
     - tx3: `em.find` + `em.remove(CascadeParent)`.
     - Верните `Object[]{orphanParentId, cascadeParentId,
       orphanChildrenLeftInDb, cascadeChildrenLeftInDb,
       orphanParentStillInDb, cascadeParentStillInDb}`
       (Long, Long, Integer/Long, Integer/Long, Boolean, Boolean).
  Тест (n = 2) перехватывает SQL вокруг вызова и проверяет: оба
  родителя и все дети исчезли (0, 0, false, false); в SQL ровно n
  `delete from orphan_children` (в маппинге OrphanParent НЕТ
  cascade = REMOVE — дети убил orphan-механизм), ровно n
  `delete from cascade_children`, по одному `delete` на каждого
  родителя; итог идентичен в обоих случаях: при удалении родителя
  оба механизма срабатывают. Различие между конструкциями
  проявляется только на ИЗМЕНЕНИЯХ коллекции (задания 02/06/08).
- Стартовый код (добавить в `OrphanCascadeService`):

```java
    /**
     * Тема 31, задание 09: tx1 — OrphanParent "T31-09 ORPHAN" и
     * CascadeParent "T31-09 CASCADE", у каждого childrenPerParent
     * детей; tx2 — em.remove(OrphanParent); tx3 —
     * em.remove(CascadeParent).
     * Вернуть Object[]{orphanParentId, cascadeParentId,
     * orphanChildrenLeftInDb, cascadeChildrenLeftInDb,
     * orphanParentStillInDb, cascadeParentStillInDb}.
     */
    public Object[] compareParentRemoval(int childrenPerParent) {
        // TODO: тема 31, задание 09
        throw new UnsupportedOperationException("TASK-09");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t31.TASK09Test#bothMechanismsDeleteChildrenOnParentRemoval
```

- Критерий приёмки:
  - тест зелёный;
  - оба родителя и все дети удалены из БД;
  - в перехваченном SQL n DELETE детей с каждой стороны и по одному
    DELETE родителя;
  - выводы зафиксированы: при удалении РОДИТЕЛЯ orphanRemoval и
    cascade = REMOVE дают один и тот же результат.
- Подсказка (не решение):
  здесь оба механизма сходятся: `em.remove(родитель)` делает всех
  детей сиротами (orphanRemoval) И является операцией remove,
  каскадируемой на детей (cascade = REMOVE) — отсюда и путаница,
  которую разбирает задание 10.
