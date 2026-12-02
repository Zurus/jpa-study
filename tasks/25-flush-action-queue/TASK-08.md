# Задание 08. orphanRemoval: физическое удаление orphana
- Тема: Flush и ActionQueue
- Difficulty: 8/10
- Что нужно сделать:
Добавьте в `ActionQueueService` метод
`boolean removeProductFromCategory(Long categoryId, Long productId)`.
В одной транзакции: загрузите категорию `em.find`, инициализируйте
её коллекцию (`c.getProducts()`), найдите в ней товар по id и
выньте `products.remove(p)`. Возвращайте true, если товар найден
и вынят, иначе false. Тест создаёт категорию с одним товаром,
у которого есть тег (@ElementCollection), перехватывает SQL и
проверяет: ровно один DELETE `products` (orphanRemoval превратил
вынимание «взрослого» товара в EntityDeleteAction), auxiliary-DELETE
по `product_tags` выполнен РАНЬШЕ DELETE строки, товара и его тегов
в БД нет, категория осталась.
- Стартовый код:
```java
// ActionQueueService.java (метод добавляется)
    // TODO: тема 25, задание 08
    // boolean removeProductFromCategory(Long categoryId, Long productId)
    // одна транзакция: em.find категории, c.getProducts(),
    // найти по id, remove из коллекции; вернуть true/false
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t25.TASK08Test#orphanIsDeletedWithAuxiliaryRowsFirst
```
- Критерий приёмки:
Тест проходит: метод вернул true; в перехваченном SQL ровно один
DELETE `products`, DELETE `product_tags` есть и стоит раньше него;
в БД нет ни товара, ни его тегов; категория на месте.
- Подсказка (не решение):
`orphanRemoval = true` означает: элемент, который УБРАЛИ из
коллекции и который НЕ является новым, удаляется. Для «взрослого»
(orphan-сущность с id) это EntityDeleteAction — строка уходит.
Если бы элемента в БД ещё не было, Hibernate просто бы не
инсёртил его. Коллекцию обязательно инициализируйте ДО поиска —
иначе Hibernate не увидит, что элемент пропал из её состояния.
