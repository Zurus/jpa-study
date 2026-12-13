# Задание 07. Составной курсор (цена, id): следующая страница

- Тема: Keyset pagination
- Difficulty: 7/10
- Что нужно сделать: добавить метод
  `List<Long> pageAfterPrice(String categoryName, BigDecimal lastPrice,
  Long lastId, int size)` — страница в порядке (цена ASC, id ASC), строго
  ПОСЛЕ пары курсора. Цена НЕ уникальна, поэтому «строго после» — дизъюнкция:
  `(p.price > :lastPrice) OR (p.price = :lastPrice AND p.id > :lastId)`.
  Тогда товары с равной цене не теряются и не дублируются на границе страниц.
  `lastPrice == null` (и `lastId == null`) — первая страница. Один SELECT.
- Стартовый код:
```java
    /**
     * Тема 35, задание 07: keyset по НЕУНИКАЛЬНОМУ ключу сортировки.
     * Строго после пары (lastPrice, lastId): price > p OR (price = p AND id > i).
     */
    public List<Long> pageAfterPrice(String categoryName, BigDecimal lastPrice,
                                     Long lastId, int size) {
        // TODO: тема 35, задание 07
        throw new UnsupportedOperationException("TASK-07");
    }
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t35.TASK07Test#compositeCursorNext
```
- Критерий приёмки:
  - null-курсор — первая страница в порядке (цена, id);
  - курсор СРЕДИ группы равных цен — продолжение не теряет строки той же
    цены (ловушка: `price > :lastPrice` без привязки к id их проедает);
  - курсор на КРАЮ группы — продолжение начинается со следующей цены,
    без повтора всей группы (ловушка: `price >= :lastPrice`);
  - ровно один SELECT; без OFFSET.
- Подсказка (не решение): лексикографическое сравнение пар — это и есть
  дизъюнкция «больше по первому компоненту ИЛИ равен по первому и больше
  по второму».
