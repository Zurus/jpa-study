# Задание 04. Bulk update с условием: скидка по составному фильтру

- Тема: Batch update и массовые операции
- Difficulty: 4/10
- Что нужно сделать:
  1. В сервисе `ProductBatchService` реализуйте метод
     `int discountEligible(String prefix, BigDecimal factor, int minStock)`
     — массовое применение процентной скидки по составному условию:
     - в одной транзакции выполните bulk UPDATE из
       `ProductBatchRepository#discountEligible(prefix, factor, minStock)`
       (контракт — в README: цена умножается на `factor` только у
       товаров партии с `status = ACTIVE` и `stockQuantity >= minStock`);
     - верните число затронутых строк.
- Суть: условие batch-операции задаёт её ГРАНИЦУ: порог остатка
  включителен (`>=`), статус — часть фильтра; строки у самой границы
  (остаток ровно `minStock`) попадают в операцию, строки чуть ниже —
  нет, и их цены не трогаются.
- Тест создаёт 5 товаров `T44-04-P1..P5`: (100.00, остаток 10,
  ACTIVE), (100.00, 5, ACTIVE), (100.00, 4, ACTIVE), (100.00, 10,
  INACTIVE), (200.00, 10, ACTIVE), вызывает
  `discountEligible("T44-04-%", 0.90, 5)` и проверяет: возвращено 3
  (P1, P2 — граница включена, P5 — другая стартовая цена); цены в БД
  по именам: 90.00, 90.00, 100.00, 100.00, 180.00; в SQL-логе ровно
  1 `update products`.
- Стартовый код (добавить в `ProductBatchService`):

```java
    /**
     * Задание 04: скидка по составному условию (статус + порог остатка).
     */
    public int discountEligible(String prefix, BigDecimal factor, int minStock) {
        // TODO: одна транзакция:
        //       batchRepository.discountEligible(prefix, factor, minStock);
        //       вернуть число затронутых строк.
        throw new UnsupportedOperationException("TASK-04");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t44.TASK04Test#conditionalBulkUpdatesOnlyEligibleRows
```

- Критерий приёмки:
  - тест зелёный;
  - `discountEligible("T44-04-%", 0.90, 5)` → 3;
  - цены в БД (по возрастанию имени): 90.00, 90.00, 100.00, 100.00,
    180.00 — строка с остатком 4 и INACTIVE-строка не тронуты;
  - в SQL-логе вокруг вызова ровно 1 `update products`.
- Подсказка (не решение):
  арифметика `p.price * :factor` и литералы enum уже в контракте
  репозитория — не пересчитывайте цены сами, доверяйте условию bulk.
