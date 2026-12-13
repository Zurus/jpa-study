# Задание 02. Следующая страница по курсору

- Тема: Keyset pagination
- Difficulty: 2/10
- Что нужно сделать: добавить в `KeysetPaginationService` метод
  `List<Long> pageAfterId(String categoryName, Long lastId, int size)` — следующая
  страница keyset-пагинации: id товаров категории СТРОГО ПОСЛЕ курсора `lastId`
  (последний id предыдущей страницы) в порядке возрастания id, не больше `size`
  строк. Классический keyset-предикат — `WHERE id > :lastId`. `lastId == null`
  означает «курсора нет» и эквивалентен первой странице. Один SELECT.
- Стартовый код:
```java
    /**
     * Тема 35, задание 02: следующая страница — id товаров категории,
     * строго идущие ПОСЛЕ курсора lastId (WHERE id > :lastId), до size строк.
     * lastId == null — первая страница.
     */
    public List<Long> pageAfterId(String categoryName, Long lastId, int size) {
        // TODO: тема 35, задание 02
        throw new UnsupportedOperationException("TASK-02");
    }
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t35.TASK02Test#pageAfterCursor
```
- Критерий приёмки:
  - `pageAfterId(cat, null, size)` — первые `size` id (как первая страница);
  - `pageAfterId(cat, idN, size)` — ровно `size` id, идущих строго после `idN`;
  - курсорная строка НЕ повторяется (строгое `>`, не `>=`);
  - ровно один SELECT; в SQL есть `>` и нет `OFFSET`.
- Подсказка (не решение): условие `p.id > :lastId` добавляйте в where,
  только когда `lastId != null` (иначе Hibernate будет жаловаться на
  неприсвоенный параметр).
