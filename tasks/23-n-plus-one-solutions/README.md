# Тема 23. N+1: обнаружение и решения

N+1 — паттерн, при котором одна сущность загружается одним запросом, а
на каждую из N загруженных сущностей Hibernate стреляет отдельным
SELECT-ом за её LAZY-ассоциацию/коллекцию. Тема проходит по СПИСКАМ
все формы N+1 в модели проекта (Category 1—N Product, Product N—1
Category, Product N—N Tag, Product — @ElementCollection) и каждое
лечение: JOIN FETCH, @EntityGraph, @BatchSize, плоская DTO-проекция —
и показывает главную ловушку применения: fetch join + пагинация.
Обнаружение везде одинаковое: Hibernate Statistics
(`getPrepareStatementCount()` + `Statistics.clear()` перед окном
замера) — тесты темы делают это систематически.

## Что в теме

- обнаружение: список категорий + цикл по LAZY-коллекции — 1 + N = 5
  запросов, пустая коллекция тоже стоит SELECT;
- лечение @OneToMany через `@Query` + left join fetch: 5 -> 1, пустая
  категория остаётся в результате;
- лечение @OneToMany через `@EntityGraph` на derived-методе с
  предиктом: предикат + граф коллекции одним запросом;
- сравнение JOIN FETCH и @EntityGraph: одинаковые данные, одинаковое
  число запросов, — выбор идёт по форме кода;
- N+1 на @ManyToOne (LAZY-прокси категории): обнаружение и лечение,
  товар с null-категорией не теряется (LEFT-семантика);
- N+1 на владельском @ManyToMany (Product.productTags): обнаружение и
  лечение без «мультипликации» результата общим тегом;
- N+1 на @ElementCollection (Product.tags): обнаружение и лечение;
- @BatchSize(size = 2) на mappedBy-стороне @ManyToMany: 5 коллекций
  сворачиваются в 3 IN-батча (1 + 3 = 4 запроса вместо 1 + 5 = 6);
- плоская DTO-проекция вместо загрузки коллекций: 4 строки одним
  запросом, LAZY-коллекции не загружаются вообще;
- ловушка: count-запрос fetch join'а считает joined-строки (5 вместо
  3 категорий), а корректная пагинация — двухшаговая: count + id
  страницы + fetch по id = 3 запроса на страницу.

## Важные факты стека (проверены экспериментально)

- Среда: Hibernate 6.4.4, Java 17, Spring Boot 3, H2, JPA 3.1.
  Задания измеряются в `@DataJpaTest` (один persistence context на
  тест, rollback в конце) — `Statistics.clear()` + `em.clear()`
  между фазами.
- Пустая LAZY-коллекция стоит отдельного SELECT: за 4 категории
  (2, 1, 1, 0 товаров) наивный цикл даёт ровно 5 запросов, не 4.
- LEFT JOIN FETCH (и to-one, и to-many) сохраняет сущности с
  null/пустой ассоциацией; INNER join fetch их потеряет — все
  задания этой темы используют левый fetch join.
- `@EntityGraph(attributePaths = "products")` на derived-методе
  `findByNameStartingWith(String)` строит LEFT JOIN по коллекции:
  1 запрос, пустые категории в результате, граф и предикат
  согласуются. Для графа to-one (`"category"`) Hibernate 6.4
  так же строит LEFT JOIN — сущности с null не теряются.
- Spring Data НЕ поддерживает derived-условия размера коллекции
  (`...ByProductsSizeGreaterThan` не компилируется в запрос) —
  предикт по коллекции формулируется через имя сущности
  (`findByNameStartingWith`).
- `@BatchSize` — аннотация HIBERNATE
  `org.hibernate.annotations.BatchSize`, в 6.4 её атрибут —
  `size` (НЕ `batchSize`): `@BatchSize(size = 2)`. Работает на
  коллекциях любого типа (M2M owner, M2M mappedBy,
  @ElementCollection): неинициализированные коллекции одного
  роля собираются в IN-запросы по `size` id. 5 коллекций с
  `size = 2` -> 3 IN-батча.
- Hibernate 6.4 ограничивает fetch join коллекции по УНИКАЛЬНЫМ
  сущностям: `setMaxResults(2)` на left join fetch отдаёт 2
  сущности (с полными коллекциями), а не 2 joined-строки —
  содержимое страницы «спасает» сам Hibernate.
- Ломается именно метаданные: count-запрос запроса с join'ом
  (`select count(c) from Category c left join c.products`)
  считает JOINED-СТРОКИ, включая строку пустой категории
  (2 + 2 + 1 = 5 вместо 3) — totalPages/totalElements неверны.
- Плоская проекция `select c.name as categoryName, p.name as
  productName from Category c left join c.products p` — 1 запрос,
  по строке на товар, у пустой категории строка с null;
  LAZY-коллекции при этом не трогаются.
- Подсчёт — `getPrepareStatementCount()` (выполненные
  prepared-выборы); `IN`-батчи @BatchSize — отдельные prepared
  statements (по 1 на батч).

## 10 заданий в порядке роста сложности

| № | Сложность | Тема |
|---|-----------|------|
| 01 | 1/10 | Обнаружение N+1 на @OneToMany: сервисный отчёт «категория -> товары» (1 + 4 = 5 SQL) |
| 02 | 2/10 | Лечение: left join fetch в `CategoryRepository#findAllWithProductsJoined()` (5 -> 1) |
| 03 | 3/10 | Лечение: `@EntityGraph` на derived-методе с предиктом `findByNameStartingWith` |
| 04 | 4/10 | Сравнение: сервисный метод + record DTO, JOIN FETCH против @EntityGraph (2 SQL, данные равны) |
| 05 | 5/10 | N+1 на @ManyToOne: обнаружение и лечение, null-категория не теряется |
| 06 | 6/10 | N+1 на @ManyToMany (Product.productTags): обнаружение и лечение, без дублей сущностей |
| 07 | 7/10 | N+1 на @ElementCollection (Product.tags): обнаружение и лечение |
| 08 | 8/10 | `@BatchSize(size = 2)` на `Tag.products`: 5 коллекций -> 3 IN-батча (1 + 3 = 4 SQL) |
| 09 | 9/10 | Плоская DTO-проекция `CategoryProductPair`: 4 строки 1 запросом, LAZY не грузится |
| 10 | 10/10 | Ловушка fetch join + Pageable (count = 5 joined-строк) и двухшаговая пагинация (3 SQL) |

## Правила проекта

- Решения писать только в `src/main/java`: артефакты темы — методы
  в `CategoryRepository`, `ProductRepository`, `ProductService`,
  `ProductTagService`, аннотация `@BatchSize` на `Tag.products`
  и DTO в `com.example.jpalab.dto`; точные сигнатуры — в
  «Стартовом коде» заданий; каталога `answers/` нет.
- `mvn test-compile` — сборка; `bash verify-links.sh` — проверка
  команд в TASK-файлах; точные команды запуска — в каждом TASK-XX.md.
- Тесты темы — `@DataJpaTest` (данные создаёт тест, rollback);
  количество SQL — Hibernate Statistics в окне между
  `Statistics.clear()` и проверкой.
- Задания накопительные: задание 04 использует методы из 02 и 03.

## Разграничение с другими темами

- N+1 (тема 07): знакомство со стратегиями загрузки (fetch join,
  batch через `default_batch_fetch_size`, count-query ловушка на
  примере Category/Book). Здесь — системный каталог: каждая форма
  связи (to-one, to-many, M2M, element collection), каждый инструмент
  (JOIN FETCH, @EntityGraph, @BatchSize, проекция) и ловушка
  пагинации с рабочим решением. Новые артефакты, новые формы, новые
  константы запросов.
- DTO-проекции (тема 10): формы проекций (interface, constructor,
  OpenBean) без привязки к N+1. Здесь проекция — инструмент УСТРАНЕНИЯ
  N+1 (строки вместо загрузки коллекций).
- @ManyToMany (тема 16): устройство связи и таблицы-связки; N+1 на
  `Tag.products` здесь рассматривается только как объект batch-
  настройки.
