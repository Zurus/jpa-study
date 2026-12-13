# Задание 10. Глубокая страница (deep link): гибридный сэйк + keyset

- Тема: Keyset pagination
- Difficulty: 10/10
- Что нужно сделать: добавить метод
  `List<Long> keysetDeepPage(String categoryName, int zeroBasedPage, int size)` —
  «перепрыгнуть» на N-ю страницу (deep link / «показать страницу 27») так,
  чтобы данные выбирались keyset-выборкой. Алгоритм:
  - `zeroBasedPage == 0` — просто первая keyset-страница;
  - иначе — РОВНО ОДИН разовый OFFSET-«сэйк»: найти id последней строки
    предыдущей страницы (№ `zeroBasedPage - 1`), затем keyset-выборка
    `id > :cursor ORDER BY id ASC LIMIT size`.
  Результат обязан совпадать с чистой `LIMIT/OFFSET`-страницой — это и есть
  итоговое сравнение keyset с `Pageable`: OFFSET остаётся только в сэйке,
  сама страница — keyset.
- Стартовый код:
```java
    /**
     * Тема 35, задание 10: deep-link — OFFSET только в разовом сэйке
     * на курсор, данные страницы — keyset-выборкой (id > :cursor).
     */
    public List<Long> keysetDeepPage(String categoryName, int zeroBasedPage, int size) {
        // TODO: тема 35, задание 10
        throw new UnsupportedOperationException("TASK-10");
    }
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t35.TASK10Test#deepPageEqualsOffsetPage
```
- Критерий приёмки:
  - страница №2 (0-индекс), size 3 — id товаров 7-9, ровно как OFFSET-страница;
  - страница №0 — первая keyset-страница (сэйк не требуется);
  - минимум 2 SELECT; `OFFSET` в SQL не больше одного (только сэйк);
    ПОСЛЕДНИЙ запрос (данные страницы) — без OFFSET;
    присутствует курсорный предикат `id > :cursor`.
- Подсказка (не решение): сэйк — это обычный `offsetPageIds(cat,
  zeroBasedPage - 1, size)` из задания 05, чья последняя строка и есть курсор.
