# Задание 04. Предыдущая страница — обратный курсор

- Тема: Keyset pagination
- Difficulty: 4/10
- Что сделать: добавить метод
  `List<Long> pageBeforeId(String categoryName, Long beforeId, int size)` —
  предыдущая страница: до `size` id товаров категории, идущих в порядке
  возрастания id непосредственно ПЕРЕД строкой с id `beforeId`.
  Запросить можно только в одну сторону индекса: выбрать `size` строк с
  `p.id < :beforeId` по УБЫВАНИЮ id (LIMIT), а результат развернуть в
  возрастающий порядок в памяти. Один SELECT, без OFFSET.
- Starter code:
```java
    /**
     * Тема 35, задание 04: предыдущая страница — до size id, идущих
     * непосредственно ПЕРЕД beforeId, в ВОЗРАСТАЮЩЕМ порядке.
     * Выборка: p.id < :beforeId ORDER BY p.id DESC LIMIT size + разворот.
     */
    public List<Long> pageBeforeId(String categoryName, Long beforeId, int size) {
        // TODO: тема 35, задание 04
        throw new UnsupportedOperationException("TASK-04");
    }
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t35.TASK04Test#pageBeforeCursor
```
- Критерии приёмки:
  - `pageBeforeId(cat, idN, size)` — до `size` id, непосредственно предшествующих
    `idN`, в ВОЗРАСТАЮЩЕМ порядке (страница выглядит так же, как «следующая»);
  - строка `idN` сама в результат не входит (строгое `<`);
  - перед курсором меньше строк, чем `size` — вернуть все, что есть;
  - курсор на первой строке — пустая страница;
  - ровно один SELECT; без OFFSET.
- Подсказка (не решение): «ближайшие строки перед курсором» в индексе —
  это хвост убывающей выборки: возьмите страницу с убывающей сортировкой
  (курсор исключительно), затем разверните список в памяти.
