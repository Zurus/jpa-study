# Задание 08. Составной курсор (цена, id): предыдущая страница

- Тема: Keyset pagination
- Difficulty: 8/10
- Что нужно сделать: добавить метод
  `List<Long> pageBeforePrice(String categoryName, BigDecimal beforePrice,
  Long beforeId, int size)` — симметрично заданию 07, но назад: до `size` id
  товаров категории, идущих в порядке (цена ASC, id ASC) непосредственно
  ПЕРЕД парой (beforePrice, beforeId), результат — в ВОЗРАСТАЮЩЕМ порядке.
  «Строго перед» — обратная дизъюнкция:
  `(p.price < :bp) OR (p.price = :bp AND p.id < :bi)`.
  Запросить нужно по УБЫВАНИЮ (цена DESC, id DESC) с LIMIT, затем развернуть
  результат в памяти. Один SELECT.
- Стартовый код:
```java
    /**
     * Тема 35, задание 08: предыдущая страница по составному курсору.
     * Строго перед парой (beforePrice, beforeId): price < p OR (price = p AND id < i).
     */
    public List<Long> pageBeforePrice(String categoryName, BigDecimal beforePrice,
                                      Long beforeId, int size) {
        // TODO: тема 35, задание 08
        throw new UnsupportedOperationException("TASK-08");
    }
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t35.TASK08Test#compositeCursorPrevious
```
- Критерий приёмки:
  - курсор внутри группы равных цен — в странице нет курсорной строки,
    и нет строк той же цены, идущих после неё;
  - курсор на ПЕРВОМ товаре своей цены — продолжение уходит в предыдущую
    цену (ловушка: `price <= :bp` вернёт всю группу, включая курсор);
  - курсор на самом первом товаре — пустая страница;
  - ровно один SELECT; без OFFSET.
- Подсказка (не решение): как в задании 04 — «ближайшие перед курсором»
  это хвост убывающей выборки, плюс разворот `Collections.reverse`.
