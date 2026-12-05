# Задание 06. cascade = REMOVE: замена — старый жив, новый не сохранён

- Тема: orphanRemoval vs cascade = REMOVE
- Difficulty: 6/10
- Что нужно сделать:
  1. Добавьте в `OrphanCascadeService` метод `replaceChildInCascadeCollection`.
  2. Реализуйте `replaceChildInCascadeCollection(parentName,
     oldChildName, newChildName)`:
     - tx1: создайте `CascadeParent` с именем `parentName` и
       единственным ребёнком `oldChildName` (persist явный);
       зафиксируйте его id;
     - tx2: `em.find` родителя, выньте `oldChildName` из коллекции и
       добавьте новый transient-ребёнок (`newChildName`) — в одной
       транзакции, `em.persist` на новом **не вызывайте**; commit.
     - Верните `Object[]{oldId, newId, oldStillInDb, newChildInDb}`
       (Long, Long, Boolean, Boolean): id старого, id нового (ожидаемо
       **null** — не персистился), жив ли старый в БД, появилась ли
       строка нового в БД.
  Тест перехватывает SQL вокруг вызова и проверяет: newId == null,
  oldStillInDb == true, newChildInDb == false; в SQL 0
  `delete from cascade_children` (старый не удалён), ровно один
  `insert into cascade_children` (только сид tx1 — новый не
  персистится, нет cascade PERSIST), 0 `update cascade_children`
  (FK не обнуляется); в БД старый ребёнок жив со своим parent_id,
  строки нового нет.
- Стартовый код (добавить в `OrphanCascadeService`):

```java
    /**
     * Тема 31, задание 06: tx1 — CascadeParent (parentName) с
     * единственным ребёнком oldChildName (persist явный); tx2 —
     * вынуть старый, добавить новый (newChildName, transient),
     * em.persist на новом НЕ вызывать.
     * Вернуть Object[]{oldId, newId, oldStillInDb, newChildInDb}.
     */
    public Object[] replaceChildInCascadeCollection(String parentName,
                                                    String oldChildName,
                                                    String newChildName) {
        // TODO: тема 31, задание 06
        throw new UnsupportedOperationException("TASK-06");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t31.TASK06Test#cascadeRemoveKeepsOldChildAndSkipsNewOne
```

- Критерий приёмки:
  - тест зелёный;
  - oldStillInDb == true, newId == null, newChildInDb == false;
  - в перехваченном SQL 0 DELETE, ровно 1 INSERT (сид), 0 UPDATE;
  - в БД старый ребёнок привязан к родителю, нового нет.
- Подсказка (не решение):
  «замена» при cascade = REMOVE — двойной эффект-ловушка: старый
  остаётся (нет ни orphan-обработки, ни remove), а новый не
  сохраняется (нет PERSIST) — в памяти коллекция другая, в БД —
  прежняя.
