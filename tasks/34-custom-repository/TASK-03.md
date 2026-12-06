# Задание 03. Скалярный агрегат с арифметикой: sum(price * stock)

- Тема: Custom repository implementations
- Difficulty: 3/10
- Что нужно сделать:
  1. Добавьте в `ProductRepositoryCustom` сигнатуру:
     `BigDecimal totalStockValue(String categoryName);`
  2. Реализуйте в `ProductRepositoryImpl`: ОДИН JPQL-запрос
     `select coalesce(sum(p.price * p.stockQuantity), 0) from Product p
     where p.category.name = :name` — суммарная «стоимость остатка»
     категории. Пустая категория ⇒ 0 (благодаря coalesce), а не null.
  Почему фрагмент: агрегат по АРИФМЕТИЧЕСКОМУ выражению (произведение
  двух полей) недоступен ни в derived-запросах, ни в типовых
  @Query-примерах темы 02.
  Тест проверяет: T34-A ⇒ 80 (10 + 20 + 50); T34-B ⇒ 75 (25 + 50);
  пустая T34-C ⇒ 0 (не null); в SQL-логе ровно один `select`
  с `sum`.
- Стартовый код (добавить в `ProductRepositoryImpl`):

```java
    /**
     * Тема 34, задание 03: суммарная стоимость остатка категории
     * (sum(price * stockQuantity)); пустая категория ⇒ 0.
     */
    public BigDecimal totalStockValue(String categoryName) {
        // TODO: тема 34, задание 03
        throw new UnsupportedOperationException("TASK-03");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t34.TASK03Test#scalarAggregateWithArithmetic
```

- Критерий приёмки:
  - тест зелёный;
  - A = 80, B = 75, пустая категория = 0 (не null);
  - один `select` с `sum` — агрегат в SQL, а не в цикле Java.
- Подсказка (не решение):
  `sum` по пустой выборке возвращает null — поэтому в HQL нужна
  оборачивающая функция; тип результата запроса — `BigDecimal.class`.
