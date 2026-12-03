# Задание 03. @Where фильтрует JPA-запросы, но не native

- Тема: Soft delete
- Difficulty: 3/10
- Что нужно сделать:
  Добавьте в `SoftDeleteService` метод задания. Метод сравнивает
  «видимость» записей, title которых начинается с заданного простого
  фрагмента (без LIKE-шаблонов, например `T27-03-a`) тремя способами:
  через связанный поиск репозитория, через JPQL count и через
  native-запрос. Для JPQL/native метод сам добавляет `%` к фрагменту
  (в параметре LIKE); связному поиску передаётся фрагмент как есть.
- Стартовый код:

```java
    /**
     * Отчёт о «видимости» записей, title которых начинается с
     * простого фрагмента fragment (без LIKE-шаблонов):
     * <ul>
     *   <li>{@code activeByFinder} (Integer) — размер результата
     *       memoRepository.findByTitleContaining(fragment);</li>
     *   <li>{@code activeByJpql} (Long) — результат JPQL
     *       count-запроса с условием title LIKE fragment + "%";</li>
     *   <li>{@code allByNative} (Long) — результат native count-запроса
     *       к таблице memos с условием title LIKE fragment + "%".</li>
     * </ul>
     */
    public Map<String, Object> visibilityReport(String fragment) {
        // каждый счётчик — в своей транзакции (или в одной, выбор за вами)
        throw new UnsupportedOperationException("TASK-03");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t27.TASK03Test#whereHidesDeletedFromJpaQueries
```

- Критерий приёмки:
  - тест зелёный;
  - при 4 записях (3 с общим началом title и одна посторонняя, из трёх
    одна логически удалена): `activeByFinder = 2`, `activeByJpql = 2`,
    `allByNative = 3`;
  - native-запрос видит удалённую строку, JPA-запросы — нет.
- Подсказка (не решение):
  - `@Where` вставляет своё условие в WHERE любого JPA-запроса к
    сущности — вместе с условием самого запроса;
  - native-запрос идёт «мимо» сущности: Hibernate не знает, что
    это таблица Memo;
  - в параметр связанного поиска `%` добавлять не нужно: Spring Data
    экранирует LIKE-шаблоны в параметрах связанных методов — «шаблон»
    превратился бы в литерал.
