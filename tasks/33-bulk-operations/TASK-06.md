# Задание 06. Bulk DELETE и managed entity: «призрак» остаётся в PC

- Тема: Bulk operations и persistence context
- Difficulty: 6/10
- Что нужно сделать:
  1. Добавьте в `BulkPcProbeRepository` метод `deleteProductById`
     (код в README темы).
  2. Добавьте в `BulkOperationsService` метод `ghostManagedAfterBulkDelete`.
  3. Реализуйте `ghostManagedAfterBulkDelete(catName)` — ОДНА транзакция:
     - создайте категорию `catName` с 1 товаром по цене 100;
     - `ghost = em.find(Product, id)`;
     - `rows = bulk.deleteProductById(id)`;
     - до коммита: `em.contains(ghost)` и есть ли у `ghost`
       заполненные `name`/`price`;
     - commit.
     - Верните `Object[]{rows, wasManaged, hasFields, productId}`
       (Integer, Boolean, Boolean, Long).
  Тест перехватывает SQL вокруг вызова и проверяет: rows == **1**;
  wasManaged == **true** (призрак по-прежнему в PC!); hasFields ==
  **true** (поля на месте); `delete from products` отработал;
  после коммита в БД: 0 товаров категории, 1 категория —
  в памяти и в БД теперь два разных мира.
- Стартовый код (добавить в `BulkOperationsService`):

```java
    /**
     * Тема 33, задание 06: одна tx — категория catName с 1 товаром;
     * ghost = em.find; bulk DELETE по id; до коммита —
     * em.contains(ghost) и заполненность полей.
     * Вернуть Object[]{rows, wasManaged, hasFields, productId}.
     */
    public Object[] ghostManagedAfterBulkDelete(String catName) {
        // TODO: тема 33, задание 06
        throw new UnsupportedOperationException("TASK-06");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t33.TASK06Test#ghostManagedAfterBulkDelete
```

- Критерий приёмки:
  - тест зелёный;
  - rows == 1, wasManaged == true, hasFields == true;
  - в БД после commit: строка товара удалена, категория цела.
- Подсказка (не решение):
  persistence context — это память Hibernate о сущностях, а не
  «зеркало БД». Bulk DELETE не проходит через PC: ни find, ни
  contains, ни dirty-checking не узнают об удалённой строке.
  Такой managed-объект без строки в БД принято называть «призраком».
