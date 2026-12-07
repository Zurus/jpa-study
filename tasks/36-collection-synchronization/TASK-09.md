# Задание 09. Detached Product и merge

- Тема: Collection synchronization from DTO
- Difficulty: 9/10
- Что нужно сделать: добавьте в `ProductItemsSyncService` метод
  `Object[] detachedItemsModification(Long productId,
  List<ProductItemDto> intendedItems)` — воспроизведение типового
  сценария ошибки:
  1. tx1: загрузите `Product` по id, инициализируйте его
     коллекцию `items` (например, `size()`), завершите транзакцию —
     после commit инстанс detached;
  2. **вне открытой сессии и без merge** добавьте в коллекцию
     detached-продукта новые элементы из `intendedItems` (DTO без
     id) с обратной ссылкой на продукт;
  3. tx2: нейтивным SELECT-запросом (native) посчитайте элементы
     этого продукта в БД.
  Верните `Object[]{inMemorySize, dbCount}` — размер коллекции в
  памяти и фактическое количество строк в БД.
  Тест создаёт товар с элементом `A`, вызывает метод со списком
  `[DTO(null, "B-detached")]` и проверяет: в памяти размер 2, в БД
  1; вокруг вызова ни одного INSERT/UPDATE/DELETE по
  `product_items`. Затем тест проводит тот же замысел через
  `synchronizeItems` (управляемый Product в транзакции) и
  проверяет, что на этот раз изменение сохранилось.
- Стартовый код:

```java
    /**
     * Тема 36, задание 09: изменение коллекции DETACHED-продукта
     * (tx1 — загрузка с инициализацией коллекции, commit; вне
     * сессии — add; tx2 — native-подсчёт в БД).
     * Вернуть Object[]{inMemorySize, dbCount}.
     */
    public Object[] detachedItemsModification(Long productId, List<ProductItemDto> intendedItems) {
        // TODO: тема 36, задание 09
        throw new UnsupportedOperationException("TASK-09");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t36.TASK09Test#detachedItemsNotSavedWithoutMerge
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт `[2, 1]`: в памяти элемент появился, в БД его нет;
  - вокруг вызова 0 INSERT/UPDATE/DELETE по `product_items`;
  - во второй фазе (через `synchronizeItems`) элементы `A` и
    `B-detached` сохранены, строка `A` не пересоздана.
- Подсказка (не решение):
  Hibernate dirty-checking работает только с управляемыми
  инстансами; после commit «владельца» коллекция — просто
  in-memory список, каким бы правдоподобным ни было его изменение.
