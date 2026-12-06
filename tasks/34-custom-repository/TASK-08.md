# Задание 08. GROUP BY + бизнес-скан с ранним выходом

- Тема: Custom repository implementations
- Difficulty: 8/10
- Что нужно сделать:
  1. Добавьте в `ProductRepositoryCustom` сигнатуру:
     `Long findCategoryIdByTotalValueAtLeast(BigDecimal totalValue);`
  2. Реализуйте в `ProductRepositoryImpl`:
     - ОДИН GROUP BY-запрос возвращает кортежи
       `(id категории, sum(price * stockQuantity))`, отсортированные
       по id категории asc;
     - Java идёт по группам по порядку и останавливается на ПЕРВОЙ,
       чья сумма `>= totalValue` (ранний выход — условие проверяется
       в коде, а не в SQL);
     - если подходящей категории нет — `null` (не исключение).
  Почему фрагмент: «первая группа, удовлетворяющая условию,
  в определённом порядке» — это бизнес-скан по агрегатам: SQL
  считает суммы, Java принимает решение.
  Тест проверяет (суммы: T34-A = 80, T34-B = 75; A создана раньше,
  её id меньше): порог 76 ⇒ id категории A; порог 81 ⇒ null;
  порог 75 ⇒ id категории A (хотя проходит и B — возвращаем ПЕРВУЮ
  по id); в SQL-логе ровно один `select` с `group by`.
- Стартовый код (добавить в `ProductRepositoryImpl`):

```java
    /**
     * Тема 34, задание 08: id первой (по возрастанию id) категории,
     * у которой sum(price * stockQuantity) >= totalValue;
     * null, если такой категории нет.
     */
    public Long findCategoryIdByTotalValueAtLeast(BigDecimal totalValue) {
        // TODO: тема 34, задание 08
        throw new UnsupportedOperationException("TASK-08");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t34.TASK08Test#groupByThenScanInJava
```

- Критерий приёмки:
  - тест зелёный;
  - порог 76 ⇒ id A; порог 81 ⇒ null; порог 75 ⇒ id A (первая по id);
  - ровно один `select` с `group by`.
- Подсказка (не решение):
  кортеж результата — `Object[]`: первый элемент — id (Long),
  второй — сумма (BigDecimal в этом стеке); сравнение делайте
  через `BigDecimal.compareTo`, а не `equals`.
