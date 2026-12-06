# Задание 09. Двухфазный паттерн «агрегат → детали»

- Тема: Custom repository implementations
- Difficulty: 9/10
- Что нужно сделать:
  1. Добавьте в `ProductRepositoryCustom` сигнатуру:
     `List<Product> productsOfRichestCategory();`
  2. Реализуйте в `ProductRepositoryImpl` ДВУМИ фазами:
     - фаза 1: GROUP BY-запрос `select p.category.id,
       sum(p.price * p.stockQuantity) from Product p group by
       p.category.id` — кортежи (id категории, стоимость остатка);
     - фаза 2: Java находит категорию с МАКСИМАЛЬНОЙ суммой и
       запросом `select p from Product p where p.category.id = :id
       order by p.name asc` выбирает полные сущности её товаров.
     Если товаров нет вообще — пустой список.
  Почему фрагмент: один запрос не может и «решить» задачу
  (сравнить суммы групп), и вернуть полный граф сущностей
  победителя — поэтому логика разбивается на две фазы в коде:
  агрегат для решения, детальная выборка для результата.
  Тест проверяет (суммы: T34-A = 80, T34-B = 75): результат —
  товары A, [T34-A1, T34-A2, T34-A3] по имени asc; в SQL-логе
  ровно ДВА `select`, первый содержит `group by`.
- Стартовый код (добавить в `ProductRepositoryImpl`):

```java
    /**
     * Тема 34, задание 09: товары категории с максимальной
     * sum(price * stockQuantity), отсортированные по имени asc;
     * пусто, если товаров нет. Фаза 1 — агрегат, фаза 2 — детали.
     */
    public List<Product> productsOfRichestCategory() {
        // TODO: тема 34, задание 09
        throw new UnsupportedOperationException("TASK-09");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t34.TASK09Test#aggregateThenDetails
```

- Критерий приёмки:
  - тест зелёный;
  - победитель — T34-A (80 > 75); результат [T34-A1, T34-A2, T34-A3];
  - ровно два `select`: фаза 1 с `group by`, фаза 2 — детали.
- Подсказка (не решение):
  фаза 2 может использовать и derived-метод репозитория
  (`findByCategoryId`), и свой HQL — важно, чтобы это был ровно
  один дополнительный запрос и чтобы он делался ПОСЛЕ решения
  о победителе.
