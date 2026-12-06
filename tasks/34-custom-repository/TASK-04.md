# Задание 04. Два запроса: результат первого — параметр второго

- Тема: Custom repository implementations
- Difficulty: 4/10
- Что нужно сделать:
  1. Добавьте в `ProductRepositoryCustom` сигнатуру:
     `List<String> productNamesAboveCategoryAverage(String categoryName);`
  2. Реализуйте в `ProductRepositoryImpl` ДВУМЯ запросами:
     - фаза 1: `select avg(p.price) from Product p where
       p.category.name = :name` (скаляр — средняя цена категории);
     - фаза 2: имена товаров категории с ценой СТРОГО больше
       среднего: `select p.name from Product p where
       p.category.name = :name and p.price > :avg`.
     Категория без товаров ⇒ пустой список (не исключение).
  Почему фрагмент: задача демонстрирует композицию — значение,
  вычисленное первым запросом, становится параметром второго.
  ВАЖНО (факт стека): в этом стеке `avg(price)` возвращает `Double`,
  а не `BigDecimal` — принимайте результат фазы 1 как `Number`
  и конвертируйте в `BigDecimal` (например, через `toString()`).
  Тест проверяет: T34-A (цены 10, 5, 50; avg = 21.67) ⇒ [T34-A3];
  T34-B (цены 25, 25; avg = 25) ⇒ пусто (строгое неравенство);
  пустая T34-C ⇒ пусто; в SQL-логе ровно ДВА `select`, первый из них
  содержит `avg`.
- Стартовый код (добавить в `ProductRepositoryImpl`):

```java
    /**
     * Тема 34, задание 04: имена товаров категории с ценой строго
     * выше средней цены категории. Два запроса: avg, затем filter.
     * Пустая категория ⇒ пустой список.
     */
    public List<String> productNamesAboveCategoryAverage(String categoryName) {
        // TODO: тема 34, задание 04
        throw new UnsupportedOperationException("TASK-04");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t34.TASK04Test#twoStepAverageFilter
```

- Критерий приёмки:
  - тест зелёный;
  - A ⇒ [T34-A3]; B ⇒ []; пустая ⇒ [];
  - ровно два `select`; первый — агрегат `avg` (среднее считается
    отдельным запросом, а не подзапросом).
- Подсказка (не решение):
  `avg` по пустой группе — null: проверку на null делайте ДО
  второго запроса, иначе в параметр пойдёт null.
