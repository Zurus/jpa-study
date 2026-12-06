# Задание 07. Bulk DELETE + clearAutomatically: призрака нет

- Тема: Bulk operations и persistence context
- Difficulty: 7/10
- Что нужно сделать:
  1. Добавьте в `BulkPcProbeRepository` метод `deleteProductByIdCleared`
     (тот же JPQL, что у `deleteProductById`, но
     `@Modifying(clearAutomatically = true)` — код в README темы).
  2. Добавьте в `BulkOperationsService` метод `clearAutomaticallyAfterDelete`.
  3. Реализуйте `clearAutomaticallyAfterDelete(catName)` — ОДНА транзакция:
     - создайте категорию `catName` с 1 товаром по цене 100;
     - `inst = em.find(Product, id)`; `containsBefore = em.contains(inst)`;
     - `rows = bulk.deleteProductByIdCleared(id)`;
     - после bulk: `containsAfter = em.contains(inst)`,
       `refound = em.find(Product, id)`;
     - commit.
     - Верните `Object[]{rows, containsBefore, containsAfter, reFindIsNullOrphaned}`
       (Integer, Boolean, Boolean, Boolean).
  Тест перехватывает SQL вокруг вызова и проверяет: rows == **1**;
  containsBefore == **true**; containsAfter == **false**;
  reFindIsNullOrphaned == **true** (повторный find — null: ни в PC,
  ни в БД); `delete from products` отработал; в БД после commit —
  0 товаров категории.
- Стартовый код (добавить в `BulkOperationsService`):

```java
    /**
     * Тема 33, задание 07: одна tx — категория catName с 1 товаром;
     * inst = em.find; bulk DELETE c clearAutomatically = true по id;
     * после bulk — em.contains(inst) и повторный em.find.
     * Вернуть Object[]{rows, containsBefore, containsAfter, reFindIsNullOrphaned}.
     */
    public Object[] clearAutomaticallyAfterDelete(String catName) {
        // TODO: тема 33, задание 07
        throw new UnsupportedOperationException("TASK-07");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t33.TASK07Test#clearAutomaticallyAfterDelete
```

- Критерий приёмки:
  - тест зелёный;
  - containsBefore == true, containsAfter == false;
  - повторный `em.find` — null;
  - в БД после commit: 0 товаров категории.
- Подсказка (не решение):
  контраст с заданием 06 в единственном атрибуте `@Modifying`:
  с `clearAutomatically` после bulk PC пуст — «призрака» нет,
  и любой следующий доступ к данным пойдёт в БД.
