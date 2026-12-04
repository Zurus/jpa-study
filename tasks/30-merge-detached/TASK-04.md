# Задание 04. merge: изменение возвращённого объекта сохраняется

- Тема: merge() и detached entity
- Difficulty: 4/10
- Что нужно сделать:
  1. Добавьте в `MergeService` метод
     `changeToCopyAfterMergeIsPersisted`.
  2. Реализуйте:
     - tx1: `Product p = em.find(Product.class, productId)`; commit —
       инстанс detached (без изменений);
     - tx2: `Product m = em.merge(p)`; затем `m.setName(finalName)` —
       изменение УПРАВЛЯЕМОЙ копии после merge; commit.
     - Верните `m.getName()` (String).
  Тест сеет один товар, перехватывает SQL и проверяет: возвращённое
  имя == finalName; в БД имя == finalName (изменение копии после merge
  дошло до БД); в SQL 2 SELECT (загрузка в tx1 + загрузка строки
  merge) и ровно 1 UPDATE (dirty checking при commit увидел
  изменение копии).
- Стартовый код (добавить в `MergeService`):

```java
    /**
     * Тема 30, задание 04: tx1 — em.find (detached, без изменений);
     * tx2 — m = em.merge(p); m.setName(finalName); commit;
     * вернуть m.getName().
     */
    public String changeToCopyAfterMergeIsPersisted(Long productId,
                                                    String finalName) {
        // TODO: тема 30, задание 04
        throw new UnsupportedOperationException("TASK-04");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t30.TASK04Test#changeToManagedCopyAfterMergeIsPersisted
```

- Критерий приёмки:
  - тест зелёный;
  - возвращённое значение и имя в БД — finalName;
  - в SQL 2 SELECT и ровно 1 UPDATE по таблице `products`.
- Подсказка (не решение):
  инстанс, возвращённый merge, управляем, пока жива сессия: изменение
  в нём после merge — обычное «грязное» изменение, и dirty checking
  при commit допишет его в БД.
