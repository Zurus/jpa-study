# Задание 06. merge: SELECT только при отсутствии строки в контексте

- Тема: merge() и detached entity
- Difficulty: 6/10
- Что нужно сделать:
  1. Добавьте в `MergeService` метод
     `mergeExecutesSelectOnlyWhenRowNotInContext`.
  2. Реализуйте (два товара, без изменений состояния):
     - tx1: `em.find(Product.class, productIdA)` и
       `em.find(Product.class, productIdB)` — получаем два detached
       объекта, состояния не меняем;
     - tx2 (новый контекст): `em.merge(detachedA)` — число SELECT по
       таблице `products` в этой транзакции посчитайте по дельте
       `SqlCapture.statements().size()` (тест уже вооружил перехват
       вокруг всего вызова; `SqlCapture.start()/stop()` внутри метода
       НЕ вызывать — start() очищает общий буфер);
     - tx3 (новый контекст): сначала `em.find(Product.class,
       productIdB)`, затем `em.merge(detachedB)` — число SELECT
       посчитайте тем же способом (дельта до/после tx3);
     - Верните `Object[]{selectsWhenRowAbsent, selectsWhenRowPresent}`
       (Long, Long).
  Тест сеет два товара, перехватывает SQL вокруг всего вызова и
  проверяет: [1, 1] — в новом контексте merge выполняет один SELECT
  (загружает строку), а когда строка уже в контексте (после find в той
  же транзакции) merge дополнительного SELECT не выполняет (в tx3
  всего один SELECT — сам find); UPDATE и INSERT отсутствуют, БД не
  изменилась.
- Стартовый код (добавить в `MergeService`):

```java
    /**
     * Тема 30, задание 06: tx1 — em.find обоих товаров (detached,
     * без изменений); tx2 — merge первого (новый контекст) и
     * подсчёт SELECT в этой транзакции; tx3 — em.find второго +
     * merge его detached-копии (строка уже в контексте) и подсчёт
     * SELECT в этой транзакции.
     * Вернуть Object[]{selectsWhenRowAbsent, selectsWhenRowPresent}.
     */
    public Object[] mergeExecutesSelectOnlyWhenRowNotInContext(Long productIdA,
                                                               Long productIdB) {
        // TODO: тема 30, задание 06
        throw new UnsupportedOperationException("TASK-06");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t30.TASK06Test#mergeSelectsOnlyWhenRowNotInContext
```

- Критерий приёмки:
  - тест зелёный;
  - в новом контексте: merge выполняет ровно 1 SELECT;
  - когда строка уже в контексте (после `find`): merge SELECT не
    выполняет (всего в tx3 — 1 SELECT — за `find`);
  - ни одного UPDATE/INSERT; имена товаров в БД не изменились.
- Подсказка (не решение):
  алгоритм merge сначала ищет инстанс строки в persistence context
  (identity map): нашёл — копирует состояние в существующий
  управляемый инстанс, не найдёл — выполняет SELECT.
