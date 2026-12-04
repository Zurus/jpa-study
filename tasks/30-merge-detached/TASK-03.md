# Задание 03. merge: исходный объект остаётся detached

- Тема: merge() и detached entity
- Difficulty: 3/10
- Что нужно сделать:
  1. Добавьте в `MergeService` метод
     `originalStaysDetachedAfterMerge`.
  2. Реализуйте:
     - tx1: `Product p = em.find(Product.class, productId)`; commit —
       инстанс detached;
     - `p.setName(mergeName)`;
     - tx2: `Product m = em.merge(p)`; затем измените КОПИЮ:
       `m.setName(copyEdit)`; commit.
     - Верните `Object[]{!em.contains(p) ДО commit, em.contains(m) ДО
       commit, p.getName(), m.getName()}` — (Boolean, Boolean, String,
       String): оригинал вне контекста, копия в контексте, имя в
       оригинале и в копии в памяти.
  Тест сеет один товар, перехватывает SQL и проверяет: [true, true,
  mergeName, copyEdit] — после merge оригинал остался detached и
  «заморожен» в значении на момент вызова merge (изменение копии он не
  видит), копия управляема и имеет новое имя; в БД имя == copyEdit
  (сохранено изменение КОПИИ); в SQL 2 SELECT (загрузка в tx1 +
  загрузка merge) и 1 UPDATE.
- Стартовый код (добавить в `MergeService`):

```java
    /**
     * Тема 30, задание 03: tx1 — em.find (detached); p.setName
     * (mergeName); tx2 — m = em.merge(p); m.setName(copyEdit); до
     * commit зафиксировать em.contains(p) и em.contains(m); commit.
     * Вернуть Object[]{originalIsNotManaged, copyIsManaged,
     * p.getName(), m.getName()}.
     */
    public Object[] originalStaysDetachedAfterMerge(Long productId,
                                                    String mergeName,
                                                    String copyEdit) {
        // TODO: тема 30, задание 03
        throw new UnsupportedOperationException("TASK-03");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t30.TASK03Test#originalObjectStaysDetachedAfterMerge
```

- Критерий приёмки:
  - тест зелёный;
  - `em.contains(p)` для исходного объекта после merge — false;
  - `em.contains(m)` для возвращённой копии — true;
  - в памяти: имя оригинала — mergeName, имя копии — copyEdit
    (объекты разошлись);
  - в БД имя == copyEdit; в SQL 2 SELECT и 1 UPDATE.
- Подсказка (не решение):
  merge копирует состояние в управляемый инстанс и «забывает»
  оригинал: дальше живёт копия, а у оригинала остаётся снимок состояния
  на момент вызова.
