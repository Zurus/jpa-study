# Задание 01. orphanRemoval: вынимание из коллекции даёт DELETE

- Тема: orphanRemoval vs cascade = REMOVE
- Difficulty: 1/10
- Что нужно сделать:
  1. Создайте в `src/main/java/com/example/jpalab/service/` сервис
     `OrphanCascadeService` по стартовому коду ниже (имя бина —
     `orphanCascadeService`).
  2. Реализуйте метод `removeChildFromOrphanCollection(parentName,
     childName)`:
     - tx1: создайте `OrphanParent` с именем `parentName` и двумя
       детьми: `childName` и `childName + "-sibling"` (детей добавьте
       в коллекцию до `em.persist(родитель)` — PERSIST в маппинге
       персистит их); зафиксируйте id ребёнка `childName`;
     - tx2: `em.find` родителя, выньте из его коллекции ребёнка
       `childName` (без `em.remove` на нём); commit.
     - Верните `Object[]{childId, childStillInDb}` (Long, Boolean) —
       id вынутого ребёнка и есть ли его строка в БД после commit.
  Тест перехватывает SQL вокруг вызова и проверяет: childId != null;
  childStillInDb == false; в SQL ровно ОДИН `delete from orphan_children`
  (сирота), 0 `delete from orphan_parents` (родитель жив), 0
  `update orphan_children` (orphan-удаление — DELETE, а не обнуление
  FK); в БД строка ребёнка удалена, родитель на месте и у него остался
  ровно один ребёнок (сосед).
- Стартовый код:

```java
package com.example.jpalab.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class OrphanCascadeService {

    @PersistenceContext
    private EntityManager em;

    private final TransactionTemplate tx;

    public OrphanCascadeService(PlatformTransactionManager transactionManager) {
        this.tx = new TransactionTemplate(transactionManager);
    }

    /**
     * Тема 31, задание 01: tx1 — OrphanParent (parentName) с двумя
     * детьми (childName, childName + "-sibling"); tx2 — вынуть из
     * коллекции ребёнка childName (без em.remove).
     * Вернуть Object[]{childId, childStillInDb}.
     */
    public Object[] removeChildFromOrphanCollection(String parentName, String childName) {
        // TODO: тема 31, задание 01
        throw new UnsupportedOperationException("TASK-01");
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t31.TASK01Test#orphanRemovalDeletesChildRemovedFromCollection
```

- Критерий приёмки:
  - тест зелёный;
  - childStillInDb == false, childId != null;
  - в перехваченном SQL ровно один `delete from orphan_children`,
    ни одного `delete from orphan_parents` и ни одного UPDATE;
  - в БД родитель жив, у него остался ровно один ребёнок (сосед).
- Подсказка (не решение):
  после commit сессия уже закрыта — «сироту» Hibernate находит при
  flush: сравнивает текущее содержимое коллекции родителя со
  снапшотом и DELETE-ит элементы, которых в коллекции больше нет.
