# Задание 03. persist + flush: INSERT виден запросу
- Тема: Flush и ActionQueue
- Difficulty: 3/10
- Что нужно сделать:
Добавьте в `ActionQueueService` метод
`int persistFlushAndCount(Long categoryId, String productName)`.
В одной транзакции: найдите категорию (`em.find`), создайте товар
(`productName`, price 1.00, stockQuantity 1) и привяжите его
(`p.setCategory(c)` + `c.getProducts().add(p)`), `em.persist(p)`,
затем ЯВНО `em.flush()`, затем подсчитайте JPQL-запросом
`select count(p) from Product p where p.category.id = :id` товары
этой категории. Возвращайте счётчик. Тест проверяет: счётчик == 1
(запрос видит строку, созданную в той же транзакции), и что в
перехваченном SQL INSERT товара предшествует COUNT-запросу.
- Стартовый код:
```java
// ActionQueueService.java (метод добавляется)
    // TODO: тема 25, задание 03
    // int persistFlushAndCount(Long categoryId, String productName)
    // одна транзакция: em.find категории, новый товар (price 1.00,
    // stockQuantity 1) с привязкой, persist, em.flush(),
    // count по JPQL; вернуть счётчик
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t25.TASK03Test#flushMakesInsertVisibleToQuery
```
- Критерий приёмки:
Тест проходит: метод вернул 1; в перехваченном SQL ровно один
INSERT `products`, и он стоит РАНЬШЕ COUNT-запроса по `products`;
в БД после commit у категории 1 товар.
- Подсказка (не решение):
Без flush запрос тоже «увидит» строку — Hibernate выполнит
auto-flush перед SELECT (таблица `products` входит в «подозрение»
запроса). Тест на это не падает: важно, что INSERT в итоге
предшествовал запросу. Но задание именно про явный flush —
вызовите его, чтобы момент выполнения действий был вашим, а не
Hibernate.
