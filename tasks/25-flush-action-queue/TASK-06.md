# Задание 06. Новый товар в категории: INSERT с FK, без UPDATE
- Тема: Flush и ActionQueue
- Difficulty: 6/10
- Что нужно сделать:
Добавьте в `ActionQueueService` метод
`Product addProductToCategory(String categoryName, String productName)`.
В одной транзакции: найдите категорию по имени (JPQL), создайте
товар (`productName`, price 50.00, stockQuantity 3) и свяжите
с обеих сторон: `p.setCategory(c)` и `c.getProducts().add(p)`,
persist-ите товар. Возвращайте товар. Тест создаёт пустую категорию,
перехватывает SQL и проверяет: ровно один INSERT `products`,
UPDATE `products` отсутствует (FK вставляется сразу при INSERT),
в БД FK указывает на категорию и товаров в ней 1.
- Стартовый код:
```java
// ActionQueueService.java (метод добавляется)
    // TODO: тема 25, задание 06
    // Product addProductToCategory(String categoryName, String productName)
    // одна транзакция: JPQL-поиск категории по имени, новый товар
    // (price 50.00, stockQuantity 3), связь с обеих сторон,
    // persist товара
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t25.TASK06Test#addedProductInsertedWithForeignKey
```
- Критерий приёмки:
Тест проходит: в перехваченном SQL ровно один INSERT `products`
и ноль UPDATE `products`; в БД FK нового товара == id категории,
товаров в категории 1.
- Подсказка (не решение):
ОБЛАСТЬ, в которой живёт связь, — `products.category_id`
(owning-сторона `@ManyToOne`). Если FK выставить ДО persist,
Hibernate впишет его в VALUES INSERT-а — и отдельный UPDATE
не понадобится. Однакостороннее `c.getProducts().add(p)`
без `p.setCategory(c)` связь НЕ создаст: FK останется null
(inverse-сторона в SQL не пишется).
