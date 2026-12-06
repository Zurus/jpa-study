# Задание 10. Ловушка: решение по устаревшему persistence context

- Тема: Bulk operations и persistence context
- Difficulty: 10/10
- Что нужно сделать:
  1. Добавьте в `BulkOperationsService` метод `stalePcTrap`.
  2. Реализуйте `stalePcTrap(catName)` — ОДНА транзакция:
     - создайте категорию `catName` с 2 товарами по цене 100;
     - загрузите категорию `em.find`, инициализируйте коллекцию и
       посчитайте сумму цен **в памяти** (`inMemoryTotal`);
     - `bulk.updatePricesByCategory(catId, 555)`;
     - сумма цен **из БД** через JPQL (`dbTotal`);
     - «бизнес-решение» по сумме **в памяти**: `discountEligible =
       inMemoryTotal < 300`;
     - commit.
     - Верните `Object[]{inMemoryTotal, discountEligible, dbTotal}`
       (BigDecimal, Boolean, BigDecimal).
  Тест перехватывает SQL вокруг вызова и проверяет: inMemoryTotal ==
  **200** (сумма посчитана ДО bulk — она устарела); dbTotal ==
  **1110** (реальная сумма в БД после bulk); discountEligible ==
  **true** (решение «товары дешёвые — даём скидку» принято по СТАРОЙ
  сумме 200, хотя реальная сумма в 5,5 раз больше); inMemoryTotal <
  dbTotal; bulk-UPDATE отработал; в БД после commit: оба товара по 555
  — решение о скидке принималось не об этих ценах.
- Стартовый код (добавить в `BulkOperationsService`):

```java
    /**
     * Тема 33, задание 10 (ловушка): одна tx — категория catName с
     * 2 товарами по 100; сумма из коллекции в памяти (до bulk);
     * bulk UPDATE на 555; сумма из БД (JPQL); решение «скидка» по
     * сумме в памяти (inMemoryTotal < 300).
     * Вернуть Object[]{inMemoryTotal, discountEligible, dbTotal}.
     */
    public Object[] stalePcTrap(String catName) {
        // TODO: тема 33, задание 10
        throw new UnsupportedOperationException("TASK-10");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t33.TASK10Test#stalePcTrap
```

- Критерий приёмки:
  - тест зелёный;
  - в отчёте: 200 / true / 1110;
  - в БД после commit оба товара по 555;
  - тест фиксирует рассинхрон: решение принято по данным, которые
    в 5,5 раз отличаются от реальности.
- Подсказка (не решение):
  это и есть «ловушка» темы: bulk UPDATE изменил БД, но код, который
  «уже держит данные в руках» (инициализированная коллекция,
  кэш первого уровня), продолжает видеть мир до bulk. Ни
  `TransactionRequiredException`, ни `OptimisticLockException`,
  ни предупреждений — решение просто молча принято по устаревшим
  данным. Как её закрыть? После bulk: `clearAutomatically`,
  `em.clear()`, `em.refresh()` или повторный запрос к БД —
  выбор зависит от сценария.
