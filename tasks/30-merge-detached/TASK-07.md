# Задание 07. merge без изменений: UPDATE не выполняется

- Тема: merge() и detached entity
- Difficulty: 7/10
- Что нужно сделать:
  1. Добавьте в `MergeService` метод
     `mergeWithoutChangesReturnsNewCopy`.
  2. Реализуйте:
     - tx1: `Product p = em.find(Product.class, productId)`; commit —
       инстанс detached (состояние НЕ менять);
     - tx2: `Product m = em.merge(p)`; commit;
     - верните `m != p` (Boolean) — merge вернул новый инстанс.
  Тест сеет один товар, запоминает `version` и имя из БД
  (native-SELECT), перехватывает SQL вокруг вызова и проверяет:
  возвращено true (новый инстанс); в SQL 2 SELECT (загрузка в tx1 +
  загрузка merge) и НИ ОДНОГО UPDATE — «пустой» merge строку
  загружает, но в БД ничего не пишет; имя и `version` в БД не
  изменились (`@Version` не
  подвигается).
- Стартовый код (добавить в `MergeService`):

```java
    /**
     * Тема 30, задание 07: tx1 — em.find (detached, БЕЗ изменений);
     * tx2 — m = em.merge(p); commit; вернуть m != p.
     */
    public Boolean mergeWithoutChangesReturnsNewCopy(Long productId) {
        // TODO: тема 30, задание 07
        throw new UnsupportedOperationException("TASK-07");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t30.TASK07Test#mergeWithoutChangesExecutesNoUpdate
```

- Критерий приёмки:
  - тест зелёный;
  - возвращено true (копия — другой инстанс);
  - в SQL 2 SELECT и 0 UPDATE по таблице `products`;
  - имя и `version` в БД не изменились.
- Подсказка (не решение):
  merge всегда загрузит строку, если её нет в контексте, но UPDATE при
  commit вырабатывается только если состояние управляемого инстанса
  отличается от его снапшота — здесь оно совпадает.
