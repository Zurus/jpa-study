# Задание 02. Dirty-изменение: один UPDATE при flush
- Тема: Flush и ActionQueue
- Difficulty: 2/10
- Что нужно сделать:
Добавьте в `ActionQueueService` метод
`BigDecimal changeManagedPrice(Long productId, BigDecimal newPrice)`.
В одной транзакции загрузите товар `em.find(Product.class, productId)`,
измените его цену СЕТТЕРОМ — без `repository.save()`. Возвращайте
новую цену. Тест создаёт категорию с одним товаром, перехватывает SQL
вокруг вызова и проверяет: ровно ОДИН UPDATE по таблице `products`
(dirty checking превратил изменение в EntityUpdateAction), ни одного
INSERT/DELETE, и что новая цена зафиксирована в БД.
- Стартовый код:
```java
// ActionQueueService.java (метод добавляется к заданию 01)
    // TODO: тема 25, задание 02
    // BigDecimal changeManagedPrice(Long productId, BigDecimal newPrice)
    // одна транзакция: em.find, смена price сеттером (БЕЗ save),
    // возврат новой цены
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t25.TASK02Test#dirtyChangeCommittedByFlush
```
- Критерий приёмки:
Тест проходит: в перехваченном SQL ровно один UPDATE `products`,
INSERT и DELETE отсутствуют, цена в БД равна переданной.
- Подсказка (не решение):
`save()` на уже существующей сущности здесь работает как `merge`
и даст тот же UPDATE — но задание про dirty checking, поэтому
используйте `em.find` и сеттер. UPDATE выполняется на flush:
вы его НЕ вызываете явно — его вызывает commit транзакции.
