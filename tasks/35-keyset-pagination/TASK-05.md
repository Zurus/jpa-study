# Задание 05. OFFSET-«близнец»: что стоит глубокая страница

- Тема: Keyset pagination
- Difficulty: 5/10
- Что нужно сделать: добавить метод
  `List<Long> offsetPageIds(String categoryName, int zeroBasedPage, int size)` —
  ту же страницу, которой управляет `Pageable`: по номеру страницы (0-индекс)
  — `LIMIT :size OFFSET :zeroBasedPage*size`. Метод — эталон «плохого» способа,
  с которым всё остальное задание темы сравнивается: глубокая страница
  обязывает БД пропустить `zeroBasedPage*size` строк.
- Стартовый код:
```java
    /**
     * Тема 35, задание 05: OFFSET-страница по номеру (0-индекс) —
     * то, что генерирует механизм Pageable: LIMIT size OFFSET page*size.
     */
    public List<Long> offsetPageIds(String categoryName, int zeroBasedPage, int size) {
        // TODO: тема 35, задание 05
        throw new UnsupportedOperationException("TASK-05");
    }
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t35.TASK05Test#offsetTwin
```
- Критерий приёмки:
  - страница №0 — первые `size` id; страница №2 при size 3 — товары 7-9;
  - номер вне диапазона — пустой список (не исключение);
  - ровно один SELECT; в SQL есть ровно одно `OFFSET`
    (`setFirstResult` — «сигнатура» OFFSET-страницы).
- Подсказка (не решение): `setFirstResult(zeroBasedPage * size)` +
  `setMaxResults(size)`.
