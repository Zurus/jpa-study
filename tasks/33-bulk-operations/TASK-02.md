# Задание 02. Bulk UPDATE и managed entity: в PC данные старые

- Тема: Bulk operations и persistence context
- Difficulty: 2/10
- Что нужно сделать:
  1. Добавьте в `BulkOperationsService` метод `staleManagedAfterBulkUpdate`.
  2. Реализуйте `staleManagedAfterBulkUpdate(catName)` — ОДНА транзакция:
     - создайте категорию `catName` с 1 товаром по цене 100;
     - `inst = em.find(Product, id)` — managed-экземпляр в PC;
     - `bulk.updatePricesByCategory(catId, 250)`;
     - до коммита снимите с `inst` его цену и `em.contains(inst)`;
     - commit.
     - Верните `Object[]{stalePrice, wasManaged, productId}`
       (BigDecimal, Boolean, Long).
  Тест перехватывает SQL вокруг вызова и проверяет: stalePrice == **100**
  (в памяти старая цена!), wasManaged == **true**; в SQL ровно один
  `update products` (bulk — и больше никаких UPDATE: при коммите
  построчный UPDATE НЕ идёт, т.к. устаревший экземпляр не «грязный»);
  после коммита в БД цена == 250 — bulk пережил коммит.
- Стартовый код (добавить в `BulkOperationsService`):

```java
    /**
     * Тема 33, задание 02: одна tx — категория catName с 1 товаром
     * по цене 100; inst = em.find; bulk UPDATE на 250; до коммита —
     * цена inst и em.contains(inst).
     * Вернуть Object[]{stalePrice, wasManaged, productId}.
     */
    public Object[] staleManagedAfterBulkUpdate(String catName) {
        // TODO: тема 33, задание 02
        throw new UnsupportedOperationException("TASK-02");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t33.TASK02Test#staleManagedAfterBulkUpdate
```

- Критерий приёмки:
  - тест зелёный;
  - в отчёте цена managed-экземпляра 100, `wasManaged` == true;
  - в перехваченном SQL ровно один `update products` (bulk),
    построчных UPDATE нет;
  - в БД после commit — 250.
- Подсказка (не решение):
  bulk UPDATE — это прямой SQL, у Hibernate нет «подписки» на него:
  loaded-экземпляр в PC он не знает и не обновляет. А почему при
  коммите не отправляется UPDATE со «старой» ценой, которая
  «переписала бы» bulk? Подумайте, что Hibernate сравнивает
  при flush.
