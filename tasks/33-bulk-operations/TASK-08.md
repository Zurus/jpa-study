# Задание 08. Bulk UPDATE и повторный em.find: какие данные вернутся

- Тема: Bulk operations и persistence context
- Difficulty: 8/10
- Что нужно сделать:
  1. Добавьте в `BulkOperationsService` метод `reFindAfterBulkUpdate`
     (используйте уже созданные `updatePricesByCategory` и
     `updatePricesByCategoryCleared`).
  2. Реализуйте `reFindAfterBulkUpdate(catName)` — ОДНА транзакция:
     - создайте категорию `catName` с 2 товарами (`<catName>-P1`,
       `<catName>-P2`) по цене 100;
     - **сценарий A (без clear)**: `a1 = em.find(P1)`;
       `bulk.updatePricesByCategory(catId, 250)`;
       `a2 = em.find(P1)`;
     - **сценарий B (с clear)**: `b1 = em.find(P2)`;
       `bulk.updatePricesByCategoryCleared(catId, 350)`;
       `b2 = em.find(P2)`;
     - commit.
     - Верните `Object[]{aSameInstance, aPrice, bSameInstance, bPrice}`
       (Boolean, BigDecimal, Boolean, BigDecimal).
  Тест перехватывает SQL вокруг вызова и проверяет: aSameInstance ==
  **true**, aPrice == **100** (тот же экземпляр из кэша первого уровня —
  данные не перечитаны); bSameInstance == **false**, bPrice == **350**
  (новый экземпляр, свежие данные); в БД после commit: оба товара —
  350 (вторая, cleared, bulk-операция отработала последней).
- Стартовый код (добавить в `BulkOperationsService`):

```java
    /**
     * Тема 33, задание 08: одна tx — категория catName с 2 товарами
     * (P1, P2) по цене 100. A: find(P1) -> bulk (250, без clear)
     * -> find(P1) снова. B: find(P2) -> bulk (350, clearAutomatically)
     * -> find(P2) снова.
     * Вернуть Object[]{aSameInstance, aPrice, bSameInstance, bPrice}.
     */
    public Object[] reFindAfterBulkUpdate(String catName) {
        // TODO: тема 33, задание 08
        throw new UnsupportedOperationException("TASK-08");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t33.TASK08Test#reFindAfterBulkUpdate
```

- Критерий приёмки:
  - тест зелёный;
  - A: `a1 == a2` (одна и та же идентичность), цена a2 — 100 (устаревшая);
  - B: `b1 != b2`, цена b2 — 350 (актуальная);
  - в БД после commit оба товара — 350.
- Подсказка (не решение):
  `em.find` сначала смотрит в PC: если экземпляр по id уже там —
  возвращается он, и ни одного SELECT не будет. Поэтому после bulk
  «без clear» find отдаёт того же «устаревшего» объект; после bulk
  «с clear» в PC пусто, и find делает настоящий SELECT.
