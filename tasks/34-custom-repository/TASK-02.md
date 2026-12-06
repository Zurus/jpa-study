# Задание 02. ORDER BY по вычисленному выражению

- Тема: Custom repository implementations
- Difficulty: 2/10
- Что нужно сделать:
  1. Добавьте в `ProductRepositoryCustom` сигнатуру:
     `List<Product> topByStockValue(String categoryName, int limit);`
  2. Реализуйте в `ProductRepositoryImpl`: ОДИН HQL-запрос,
     выбирающий товары категории и сортирующий их по
     `p.price * p.stockQuantity` desc («стоимость остатка»),
     тай-брейк `p.name` asc; ограничение размера выборки —
     `setMaxResults(limit)`.
  Почему фрагмент: сортировка по ВЫЧИСЛЕННОМУ выражению (произведение
  двух полей) не выражается ни derived-именем, ни декларацией на
  интерфейсе — HQL собирается в коде.
  Тест проверяет: для T34-A и limit = 2 результат [T34-A3, T34-A2]
  (стоимости: A3 = 50*1 = 50, A2 = 5*4 = 20, A1 = 10*1 = 10);
  в SQL-логе ровно один `select` и в нём `order by`.
- Стартовый код (добавить в `ProductRepositoryImpl`):

```java
    /**
     * Тема 34, задание 02: топ-«limit» товаров категории по
     * стоимости остатка (price * stockQuantity) desc, тай-брейк name asc.
     * Один HQL-запрос с setMaxResults.
     */
    public List<Product> topByStockValue(String categoryName, int limit) {
        // TODO: тема 34, задание 02
        throw new UnsupportedOperationException("TASK-02");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t34.TASK02Test#orderByComputedExpression
```

- Критерий приёмки:
  - тест зелёный;
  - топ-2 по T34-A: [T34-A3, T34-A2] (именно в этом порядке);
  - один `select` с `order by` — сортировка сделана в SQL,
    а не в Java.
- Подсказка (не решение):
  выражение в ORDER BY пишется между атрибутами сущности
  (`p.price * p.stockQuantity`) — Hibernate сам перенесёт его
  в SQL; для возврата полных сущностей используйте
  типизированный `createQuery(hql, Product.class)`.
