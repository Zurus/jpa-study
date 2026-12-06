# Тема 35: Keyset pagination

## Что изучаем

- **Проблема OFFSET**: страница по номеру = `LIMIT :size OFFSET :n*size` —
  БД обязана просканировать и пропустить первые `n*size` строк. Глубокая
  страница (№1000 при size 10) — 10 000 пропущенных строк: цена растёт
  линейно с глубиной. Это видно уже по форме SQL, а не только по времени.
- **Cursor-based (keyset) пагинация**: страница привязывается не к позиции,
  а к значению уникального ключа последней строки предыдущей страницы —
  `WHERE id > :lastId ORDER BY id ASC LIMIT :size`. Глубокая страница
  стоит столько же, сколько первая: LIMIT применяется к диапазону,
  найденному по индексу, а не к «пропущенным строкам».
- **Сортировка по уникальному ключу**: ORDER BY должен давать однозначный
  порядок (первичный ключ, либо состав `(цена, id)`), иначе границы
  страниц не определены.
- **Стабильный порядок**: keyset-страница не сдвигается при вставках и
  удалении строк ПЕРЕД курсором; OFFSET-страница «едет» — показанные
  строки дублируются, а с конца пропадают.
- **Составной курсор для неуникального ключа**: реальные списки сортируются
  по цене, а цена НЕ уникальна — «строго после» пары (цена, id) — это
  дизъюнкция; «строго перед» — обратная дизъюнкция + обратный ORDER BY
  + разворот результата.
- **hasNext без COUNT**: метод «лишней строки» (механика, которую в
  Spring Data обёртывает `Slice`): взять `size+1` и посмотреть остаток.
- **Сравнение с Pageable**: OFFSET-страница — это ровно то, что генерирует
  механизм `Pageable` (limit/offset); «глубокая ссылка» на N-ю страницу —
  гибридный паттерн: РОВНО ОДИН разовый OFFSET-«сэйк» на курсор +
  keyset-выборка данных без OFFSET.

## Контракт реализации (общий для всех 10 заданий)

Студент создаёт ОДИН сервис (накопительный: каждое задание добавляет
один метод) в `src/main/java`:

`com.example.jpalab.service.KeysetPaginationService`
(бин `keysetPaginationService`), `@Service`:

| # | Метод |
|---|-------|
| 01 | `List<Long> firstPageIds(String categoryName, int size)` |
| 02 | `List<Long> pageAfterId(String categoryName, Long lastId, int size)` |
| 03 | `boolean hasNextAfterId(String categoryName, Long lastId, int size)` |
| 04 | `List<Long> pageBeforeId(String categoryName, Long beforeId, int size)` |
| 05 | `List<Long> offsetPageIds(String categoryName, int zeroBasedPage, int size)` |
| 06 | `Object[] stabilityAfterDelete(String categoryName, Long idToDelete, int offsetPageNumber, Long cursorId, int size)` |
| 07 | `List<Long> pageAfterPrice(String categoryName, BigDecimal lastPrice, Long lastId, int size)` |
| 08 | `List<Long> pageBeforePrice(String categoryName, BigDecimal beforePrice, Long beforeId, int size)` |
| 09 | `List<Long> allIdsByPriceIteration(String categoryName, int size)` |
| 10 | `List<Long> keysetDeepPage(String categoryName, int zeroBasedPage, int size)` |

Правила:

- все методы работают **в пределах категории** (`categoryName` — фильтр
  по имени категории); тестовая фикстура изолирована своей категорией
  `T35-CAT`, поэтому другие темы и данные её не беспокоят;
- каждый метод — в своём реальном коммит-транзакции: в скелете —
  `TransactionTemplate` (или `@Transactional`);
- `lastId == null` — «курсор отсутствует», т.е. первая страница (где
  указано в задании);
- задание 06 возвращает `Object[]{keysetBefore, keysetAfter,
  offsetBefore, offsetAfter}` — четыре `List<Long>`;
- сигнатуры — ровно как в таблице (тесты вызывают методы рефлексией;
  `int` — примитив, не `Integer`).

## Задания

| # | Файл | Название | Difficulty |
|---|------|----------|-----------|
| 01 | [TASK-01.md](TASK-01.md) | Первая keyset-страница | 1/10 |
| 02 | [TASK-02.md](TASK-02.md) | Следующая страница по курсору: `WHERE id > :lastId` | 2/10 |
| 03 | [TASK-03.md](TASK-03.md) | `hasNext` без COUNT: «лишняя строка» | 3/10 |
| 04 | [TASK-04.md](TASK-04.md) | Предыдущая страница — обратный курсор | 4/10 |
| 05 | [TASK-05.md](TASK-05.md) | OFFSET-«близнец»: что стоит глубокая страница | 5/10 |
| 06 | [TASK-06.md](TASK-06.md) | Стабильный курсор против сдвига OFFSET | 6/10 |
| 07 | [TASK-07.md](TASK-07.md) | Составной курсор (цена, id): следующий | 7/10 |
| 08 | [TASK-08.md](TASK-08.md) | Составной курсор (цена, id): предыдущий | 8/10 |
| 09 | [TASK-09.md](TASK-09.md) | Полная стабильная итерация до конца | 9/10 |
| 10 | [TASK-10.md](TASK-10.md) | Глубокая страница: hybrid с OFFSET | 10/10 |

## Ключевые факты стека (Hibernate 6.4.4 / Spring Boot 3.2 / H2 — проверено экспериментом)

- `setMaxResults(n)` → в SQL `limit ?`; `setFirstResult(n)` — ещё и
  `offset ?` (нижнее регистр «offset» в тексте запроса) — это
  сигнатура OFFSET-страницы, по которой тесты отличают её от keyset.
- Keyset-страница в SQL: `... where ... id > ? order by ... limit ?` —
  без OFFSET.
- `em.remove` + последующие JPQL-чтения в одной транзакции: DELETE
  автоматически проflush-ивается перед запросом, перечитавшие запросы
  видят удаление (задание 06).
- Выборка `select p.id` отдаёт `List<Long>` (BIGINT).
- Все запросы темы — плоские (скалярные id), без каскадов и подзапросов:
  здесь измеряется форма постраничных запросов, а не fetch-стратегии.

## Границы темы

- **Тема 08 (Page/Slice/Pageable)** не дублируется: API `Page`/`Slice`/
  `PageRequest` здесь НЕ используются — изучается SQL-механика ПОД
  `Pageable` (лимит/смещение) и её keyset-альтернатива; count-запросы
  ради `totalElements`, N+1 внутри страницы — не тема.
- **Тема 13 (Specification)** не дублируется: динамические предикаты
  не строятся — курсор — это обычный именованный параметр запроса.
- **Тема 23 (N+1)** не дублируется: fetch-стратегии и замеры «1+N»
  отсутствуют — все запросы плоские.
- **Тема 34 (custom repository)**: артефакт темы — сервис с JPQL, а не
  фрагменты репозитория.

## Как проверить задание

1. Откройте `tasks/35-keyset-pagination/TASK-NN.md`.
2. Скопируйте блок «Starter code» в `KeysetPaginationService`
   (создайте класс по контракту выше, если ещё не создали).
3. Реализуйте метод по условию и подсказке (подсказка — не решение).
4. Запустите команду из блока «Тест для проверки» — должна быть зелёная.
5. Повторите для следующего задания (класс накопительный).
