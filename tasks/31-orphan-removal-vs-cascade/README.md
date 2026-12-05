# Тема 31: orphanRemoval vs cascade = REMOVE

## Что изучаем
- **`orphanRemoval = true`** (на `@OneToMany`/`@OneToOne`): при flush
  Hibernate сравнивает коллекцию управляемого родителя со снапшотом;
  элемент, который **исчез из коллекции**, считается **сиротой (orphan)**
  и получает физический `DELETE` — при этом на нём никто не вызывал
  `em.remove` и маппинг может не содержать `cascade = REMOVE`.
- **`cascade = REMOVE`**: каскадно распространяет **только операцию
  `remove`**: `em.remove(родитель)` ⇒ `em.remove(каждый ребёнок)`.
  На **изменения коллекции** (вынули элемент, `clear()`) cascade =
  REMOVE **не реагирует вовсе**: ни DELETE, ни UPDATE, FK не
  обнуляется — строка ребёнка остаётся в БД привязанной к родителю.
- **Ключевое различие**: «вынули из коллекции» — это изменение
  коллекции, а **не** операция remove. orphanRemoval реагирует на
  изменение коллекции (и на удаление родителя), cascade = REMOVE —
  только на `em.remove(родитель)`.
- **Последствия для данных**: orphan-удаление — физический DELETE
  (не обнуление FK); при cascade = REMOVE после `clear()` «пустая»
  коллекция существует только в памяти, в БД все дети на месте.
- **PERSIST — отдельная ось**: `cascade = REMOVE` не включает PERSIST —
  transient-ребёнок, добавленный в коллекцию, без явного `em.persist`
  **не сохраняется** (id остаётся null). И в этом стеке сам
  `orphanRemoval = true` PERSIST/MERGE **не подразумевает** — в
  маппинге `OrphanParent.children` PERSIST/MERGE указаны явно.
- **Ловушка**: при удалении РОДИТЕЛЯ оба механизма дают одинаковый
  результат (все дети удалены) — разница проявляется только на
  ИЗМЕНЕНИЯХ коллекции. Отсюда и путаница «а они же оба удаляют детей».

## Контракт реализации (общий для всех 10 заданий)
- Пакет и класс: `com.example.jpalab.service.OrphanCascadeService` —
  студент создаёт его в `src/main/java` (имя бина — строго
  `orphanCascadeService`).
- Инъекты: `EntityManager` (`@PersistenceContext`),
  `PlatformTransactionManager` (или `TransactionTemplate`, построенный
  на нём).
- Сущности — **стартовый код, маппинг не менять** (это и есть объект
  изучения):
  - `com.example.jpalab.entity.orphan.OrphanParent` (таблица
    `orphan_parents`: id, name) и `OrphanChild` (таблица
    `orphan_children`: id, name, parent_id — FK, `@ManyToOne(LAZY)`);
    `OrphanParent.children`:
    `@OneToMany(mappedBy = "parent",
    cascade = {PERSIST, MERGE}, orphanRemoval = true)` — **без REMOVE**;
  - `com.example.jpalab.entity.cascade.CascadeParent` (таблица
    `cascade_parents`: id, name) и `CascadeChild` (таблица
    `cascade_children`: id, name, parent_id — FK, `@ManyToOne(LAZY)`);
    `CascadeParent.children`:
    `@OneToMany(mappedBy = "parent", cascade = REMOVE)` — **без
    orphanRemoval**.
- У обоих родителей `children` — LAZY `List` (PersistentBag), есть
  helper `addChild(child)`, который ставит `child.setParent(this)`.
- Детей `CascadeParent` нужно персистить **явно** (`em.persist`) —
  cascade = REMOVE не персистит. Детей `OrphanParent` персистит
  маппинг (PERSIST в cascade) — достаточно собрать коллекцию до
  `em.persist(родитель)`.
- Задания кумулятивные: каждое добавляет в `OrphanCascadeService`
  один метод (сигнатуры и отчёты — в файлах заданий).
- Сценарные транзакции — **внутри методов студента**
  (`TransactionTemplate`); метод возвращает отчёт `Object[]`
  (состав — в файле задания; счётчики/флаги — native-SELECT через `em`).
- Тесты: `@SpringBootTest` + `TransactionTemplate`
  (пакет `com.example.jpalab.tasks.t31`), НЕ транзакционные:
  SQL — `SqlCapture`; состояние БД — native-SELECT (`JdbcTemplate`);
  очистку таблиц тест делает сам (`@AfterEach`).

## Задания
| # | Файл | Название | Сложность |
|---|------|----------|-----------|
| 1 | TASK-01.md | orphanRemoval: вынимание из коллекции даёт DELETE | 1 |
| 2 | TASK-02.md | cascade = REMOVE: вынимание из коллекции — ни одного DELETE | 2 |
| 3 | TASK-03.md | orphanRemoval: em.remove(родитель) — дети удалены | 3 |
| 4 | TASK-04.md | cascade = REMOVE: em.remove(родитель) — дети удалены | 4 |
| 5 | TASK-05.md | orphanRemoval: замена ребёнка — старый удалён, новый вставлен | 5 |
| 6 | TASK-06.md | cascade = REMOVE: замена — старый жив, новый не сохранён | 6 |
| 7 | TASK-07.md | orphanRemoval: clear() — все дети удалены | 7 |
| 8 | TASK-08.md | cascade = REMOVE: clear() — ни одного DML | 8 |
| 9 | TASK-09.md | Сравнение при удалении родителя: результат идентичен | 9 |
| 10 | TASK-10.md | Ловушка: матрица путаницы orphanRemoval vs cascade = REMOVE | 10 |

## Ключевые факты стека (Hibernate 6.4.4 / Spring Boot 3.2 / H2 — проверены экспериментально)
- orphanRemoval (маппинг без cascade = REMOVE), ребёнок вынут из
  LAZY-коллекции управляемого родителя, commit: ровно один
  `delete from orphan_children` (сирота), родитель жив, UPDATE
  (обнуление FK) нет.
- orphanRemoval, `em.remove(родитель)`: по одному
  `delete from orphan_children` на каждого ребёнка + один
  `delete from orphan_parents`.
- cascade = REMOVE, ребёнок вынут из коллекции, commit: 0 DELETE,
  0 UPDATE — строка ребёнка на месте, `parent_id` не изменён.
- cascade = REMOVE, `em.remove(родитель)`: по одному
  `delete from cascade_children` на каждого ребёнка + один
  `delete from cascade_parents` (каскад операции remove).
- `clear()` коллекции: orphanRemoval — N DELETE детей (родитель жив);
  cascade = REMOVE — никакого DML, все N строк детей остались
  привязаны к родителю.
- Замена (вынуть старый + добавить новый): orphanRemoval — 1 DELETE
  (старый) + 1 INSERT (новый, FK на родителя); cascade = REMOVE —
  0 DELETE (старый жив с FK), новый transient-ребёнок не персистится
  (0 INSERT, id объекта остаётся null — cascade = REMOVE не включает
  PERSIST).
- `em.persist(родитель)` с transient-ребёнком в коллекции: сохраняется
  ребёнок только если в маппинге есть PERSIST (в `OrphanParent` — есть;
  в `CascadeParent` — нет: родителя вставил, ребёнка — нет, ни id, ни
  строки).
- Факт стека: в Hibernate 6.4 сам по себе `orphanRemoval = true`
  PERSIST/MERGE не подразумевает — transient-дети нового родителя без
  явного PERSIST в маппинге **не сохраняются** (проверено
  экспериментально; поэтому в стартовом коде PERSIST/MERGE указаны
  явно).
- orphan-удаление всегда физический DELETE: UPDATE с обнулением FK
  `parent_id` не вырабатывается ни в одном из сценариев.

## Границы темы
- Не дублируем тему 24 (collections lazy modification): там объект
  изучения — механика изменения LAZY-коллекций (загрузка, UPDATE FK,
  batch); здесь LAZY-коллекция — лишь инструмент, объект изучения —
  **разница в судьбе строк детей** при одинаковых операциях с
  коллекцией у двух разных маппингов.
- Не дублируем тему 25 (flush/ActionQueue): там — порядок DML в
  ActionQueue; здесь — только присутствие/отсутствие DELETE и итоговое
  состояние БД (порядок строк не проверяется).
- Не дублируем тему 06 (one-to-many): там — базовый OneToMany
  маппинг Category/Product; здесь — специализированная пара сущностей
  под сравнение двух механизмов удаления.
- Не дублируем тему 29 (lazy proxy vs collection): семантика LAZY
  здесь не изучается (коллекция просто загружается до изменения).
- Не дублируем тему 11 (lifecycle): состояния сущностей не объект
  изучения — только поведение механизмов удаления при commit.

## Как проверять задание
1. Реализуйте метод в `OrphanCascadeService` по контракту выше.
2. Запустите команду из блока «Тест для проверки» в файле задания.
3. Задание выполнено, когда тест зелёный и выполнены пункты
   «Критерий приёмки».

Решения в этой папке не раскрываются.
