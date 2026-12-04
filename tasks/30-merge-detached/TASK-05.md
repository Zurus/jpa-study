# Задание 05. merge: изменение исходного объекта не сохраняется

- Тема: merge() и detached entity
- Difficulty: 5/10
- Что нужно сделать:
  1. Добавьте в `MergeService` метод
     `changeToOriginalAfterMergeIsNotPersisted`.
  2. Реализуйте:
     - tx1: `Product p = em.find(Product.class, productId)`; commit —
       инстанс detached;
     - `p.setName(mergedName)`;
     - tx2: `Product m = em.merge(p)`; затем измените ОРИГИНАЛ
       (тот самый `p`, который передали в merge):
       `p.setName(lostName)`; commit.
     - Верните `Object[]{p.getName(), m.getName()}` (String, String) —
       имена в памяти в оригинале и в копии.
  Тест сеет один товар, перехватывает SQL и проверяет: в памяти
  оригинал — lostName, копия — mergedName (объекты разошлись); в БД
  имя == mergedName, а НЕ lostName — изменение оригинала после merge
  молча потеряно (без исключений); в SQL 2 SELECT (загрузка в tx1 +
  загрузка merge) и ровно 1 UPDATE (merge с изменением до merge;
  «потерянное» изменение UPDATE не сгенерировало).
- Стартовый код (добавить в `MergeService`):

```java
    /**
     * Тема 30, задание 05: tx1 — em.find (detached); p.setName
     * (mergedName); tx2 — m = em.merge(p); затем p.setName(lostName)
     * — изменение ОРИГИНАЛА после merge; commit.
     * Вернуть Object[]{p.getName(), m.getName()}.
     */
    public Object[] changeToOriginalAfterMergeIsNotPersisted(Long productId,
                                                             String mergedName,
                                                             String lostName) {
        // TODO: тема 30, задание 05
        throw new UnsupportedOperationException("TASK-05");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t30.TASK05Test#changeToOriginalAfterMergeIsNotPersisted
```

- Критерий приёмки:
  - тест зелёный;
  - в памяти: оригинал — lostName, копия — mergedName;
  - в БД имя == mergedName (lostName в БД нет);
  - в SQL 2 SELECT и ровно 1 UPDATE; исключений нет.
- Подсказка (не решение):
  после merge сессия отслеживает копию, а не тот объект, который вы
  передали: изменение «старого» объекта в этой транзакции не видит
  никакой managed-инстанс — и никакого UPDATE оно не порождает.
