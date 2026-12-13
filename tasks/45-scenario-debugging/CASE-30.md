# Кейс 30. merge без присвоения результата

- Тема: merge() и detached entity (тема 30)
- Difficulty: 10/10
- Сценарий: товар уже «живёт» на клиенте в откреплённом (detached)
  виде — его загрузила `ScenarioProductMergeService.load` в
  завершённой транзакции. Метод `applyStockUpdates` применяет к нему
  два последовательных обновления остатка — итоговое значение в БД
  должно стать ПОСЛЕДНИМ указанным (88). Сейчас `em.merge(detached)`
  копирует состояние в управляемую сущность и возвращает ЕЁ, не
  изменяя переданный detached-объект; код игнорирует возвращаемую
  копию и продолжает править исходный detached-объект — последнее
  обновление (88) теряется, в БД остаётся промежуточное значение (77).
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/service/ScenarioProductMergeService.java`)
  и исправь его, чтобы в БД оказался итоговый (последний) остаток.
  Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/example/jpalab/service/ScenarioProductMergeService.java`):

```java
@Transactional
public void applyStockUpdates(Product detached, int firstStock, int finalStock) {
    detached.setStockQuantity(firstStock);
    em.merge(detached); // управляемая копия с firstStock; возвращаемое значение пропущено
    detached.setStockQuantity(finalStock); // правим исходный detached-объект -> теряется
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE30Test#lastUpdateWinsAfterMerge
```

- Критерий приёмки:
  - тест зелёный;
  - в БД остаток равен 88 (последнее обновление), а не промежуточное
    77.
- Подсказка (не решение): `merge` не изменяет переданный
  detached-объект — продолжай работать с тем, что он возвращает.
