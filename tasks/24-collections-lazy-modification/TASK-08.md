# Задание 08. Удаление элемента LAZY-коллекции (orphanRemoval)
- Тема: Collections
- Difficulty: 8/10
- Что нужно сделать:
Добавьте в `CollectionBehaviorService` метод
`boolean removeProductFromCategory(Long categoryId, Long productId)`:
в одной транзакции загрузите `Category` по id, найдите в его
(NEИНИЦИАЛИЗИРОВАННОЙ) коллекции `products` элемент с данным id
(обращение инициализирует коллекцию) и удалите ЭЛЕМЕНТ ИЗ
КОЛЛЕКЦИИ — `orphanRemoval = true` сам выполнит DELETE; верните
true. НЕ используйте `em.remove`. Тест создаёт категорию с 3
товарами, замеряет prepared statements вокруг вызова и нейтивно
проверяет итог: ровно 6 SQL — SELECT категории (1) + SELECT
LAZY-коллекции (1) + 3 DELETE вспомогательных строк Product
(`product_attributes`, `product_tag_link`, `product_tags` —
@ElementCollection и M2M-связка) + DELETE самой строки (1);
удалённой строки в БД нет; остальные 2 товара на месте.
- Стартовый код:
```java
// CollectionBehaviorService.java
    // TODO: тема 24, задание 08
    // boolean removeProductFromCategory(Long categoryId, Long productId)
    // в одной транзакции: em.find, найти элемент коллекции по id,
    // c.getProducts().remove(victim) (orphanRemoval), вернуть true
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t24.TASK08Test#removeProductFromLazyCollection
```
- Критерий приёмки:
Тест проходит: метод вернул true, вокруг вызова ровно 6 prepared
statements, нейтивно строки нет, у категории 2 товара.
- Подсказка (не решение):
«Лишние» 3 DELETE не ваши — это Hibernate снимает вспомогательные
строки Product (у него две @ElementCollection-таблицы и M2M-
таблица-связка) перед DELETE сущности; константа 6 включает их.
Если у вас 4 SQL — вероятно, вы удаляли через `em.remove`
(без загрузки коллекции родителя), а это другое задание.
