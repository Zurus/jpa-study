# Задание 03. `hasNext` без COUNT: «лишняя строка»

- Тема: Keyset pagination
- Difficulty: 3/10
- Что нужно сделать: добавить метод
  `boolean hasNextAfterId(String categoryName, Long lastId, int size)` — есть ли
  следующая страница после курсора `lastId`, без отдельного COUNT-запроса.
  Механика «лишней строки» (то, что Spring Data обёртывает в `Slice`): одним
  запросом взять `size + 1` строк после курсора — если принесли больше, чем `size`,
  следующая страница существует. Один SELECT (ровно один), COUNT запрещён.
- Стартовый код:
```java
    /**
     * Тема 35, задание 03: hasNext после курсора БЕЗ COUNT —
     * одним запросом запрашиваем size + 1 строк после lastId.
     */
    public boolean hasNextAfterId(String categoryName, Long lastId, int size) {
        // TODO: тема 35, задание 03
        throw new UnsupportedOperationException("TASK-03");
    }
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t35.TASK03Test#hasNextByExtraRow
```
- Критерий приёмки:
  - после курсора строк больше, чем `size` → `true`;
  - ровно `size` → `false` (последняя страница заполнена целиком);
  - меньше `size` (или нуль) → `false`;
  - `lastId == null` — курсор отсутствует: считаем от начала таблицы;
  - один SELECT; в SQL нет `count(`.
- Подсказка (не решение): `setMaxResults(size + 1)` и сравнение
  `resultList.size() > size`.
