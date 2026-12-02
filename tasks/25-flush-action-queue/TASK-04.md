# Задание 04. em.remove: DELETE на flush, auxiliary раньше
- Тема: Flush и ActionQueue
- Difficulty: 4/10
- Что нужно сделать:
Добавьте в `ActionQueueService` метод
`void deleteProductById(Long productId)`. В одной транзакции
загрузите товар `em.find` и удалите `em.remove`. Тест создаёт
категорию с одним товаром (без тегов), перехватывает SQL вокруг
вызова и проверяет: ровно ОДИН DELETE строки `products`
(EntityDeleteAction), auxiliary-DELETE по `product_tags` выполнен
ПЕРЕД ним (очистка элементных коллекций предшествует удалению
строки), строка исчезла из БД, а категория осталась.
- Стартовый код:
```java
// ActionQueueService.java (метод добавляется)
    // TODO: тема 25, задание 04
    // void deleteProductById(Long productId)
    // одна транзакция: em.find + em.remove
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t25.TASK04Test#removeIssuesDeleteOnFlush
```
- Критерий приёмки:
Тест проходит: в перехваченном SQL ровно один DELETE `products`,
DELETE `product_tags` есть и стоит раньше него; товара в БД нет,
категория на месте.
- Подсказка (не решение):
`em.remove` сам по себе SQL не выполняет — EntityDeleteAction
выполняется на flush. У Product есть @ElementCollection-таблицы
(`product_tags`, `product_attributes`) и M2M-связка
(`product_tag_link`): перед удалением строки Hibernate снимает
их auxiliary-строки — поэтому в логе DELETE `products` будет не
единственным DELETE, но именно по таблице `products` должен быть
ровно один.
