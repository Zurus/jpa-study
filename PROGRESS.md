# Прогресс

## Аудит
- Найдено дублирующих заданий: 0
- Найдено устаревших заданий: 4
- Найдено тестов без соответствия заданию: 0
- Исправлено заданий: 204
- Исправлено тестов: 0
- mvn test: Tests run: 270, Failures: 267, Errors: 3, Skipped: 0 —
  корректная красная линия (3 ожидаемых error — базовая линия тем 17/18:
  нет таблицы `products_base` (задания 17.03/17.04) и нет колонки
  `BASE_AMOUNT` (задание 18.02); все остальные failures — красные линии
  нереализованных заданий; зелёных тестов до реализации нет)

## Текущее состояние
- Тем: 32
- TASK-файлов: 320
- Тестовых классов: 320
- mvn test (после темы 28): Tests run: 280, Failures: 277, Errors: 3,
  Skipped: 0 — корректная красная линия (267+10 failures — красные
  линии нереализованных заданий; 3 ожидаемых error — базовая линия
  тем 17/18: нет таблицы `products_base` (задания 17.03/17.04) и нет
  колонки `BASE_AMOUNT` (задание 18.02); зелёных тестов до
  реализации нет)
- mvn test (после темы 29): Tests run: 290, Failures: 287, Errors: 3,
  Skipped: 0 — та же корректная красная линия + 10 новых красных
  тестов темы 29.
- mvn test (после темы 30): Tests run: 300, Failures: 297, Errors: 3,
  Skipped: 0 — та же корректная красная линия + 10 новых красных
  тестов темы 30.
- mvn test (после темы 31): Tests run: 310, Failures: 307, Errors: 3,
  Skipped: 0 — та же корректная красная линия + 10 новых красных
  тестов темы 31 (бина 'orphanCascadeService' нет).
- mvn test (после темы 32): Tests run: 320, Failures: 317, Errors: 3,
  Skipped: 0 — та же корректная красная линия + 10 новых красных
  тестов темы 32 (бина 'selfInvocationService' нет).

## План завершения
- [x] Тема 28: Dirty checking и snapshot
- [x] Тема 29: LAZY proxy vs LAZY collection
- [x] Тема 30: merge() и detached entity
- [x] Тема 31: orphanRemoval vs cascade = REMOVE
- [x] Тема 32: @Transactional: self-invocation
- [ ] Тема 33: Bulk operations и persistence context
- [ ] Тема 34: Custom repository implementations — опционально
- [ ] Тема 35: Keyset pagination — опционально
- [ ] Финальный аудит и README

## Следующий шаг
Создать задания и тесты темы 33: Bulk operations и persistence context.

## Детали аудита

### 1. Дубли (проверено, нарушений нет)
Совпадающие сигнатуры, допустимые повторные сценарии (разные цели/артефакты):
- `moveProductToCategory(Long, String)` — 05/TASK-10
  (`ProductLifecycleService`: откат транзакции восстанавливает FK) и
  19/TASK-04 (`ProductService`: `MANDATORY` — без транзакции тело не
  выполняется). Разные классы, разные учебные цели — не дубль.
- `getCategoryName()`/`getProductName()` — тема 10 (проекции:
  `ProductSummary` и др.) и 23/TASK-09 (новый DTO
  `com.example.jpalab.dto.CategoryProductPair`). Разные интерфейсы,
  разные запросы — не дубль.
- `listProductsWithCategoryNames()` — 07/TASK-01 и 07/TASK-10:
  накопительный дизайн темы 07 (T10 сравнивает с T01) — осознанный повтор.
- Упоминание `ActionQueue` в 26/TASK-06 — только в подсказке как механизм
  сортировки Hibernate (`order_inserts`), не пересекается с темой 25.

### 2. Раскрытые решения (найдено 4, исправлено)
- `20-pessimistic-locking/TASK-01.md` — в подсказке был готовый JPQL
  `select p from Product p where p.name = :name`; заменён на
  направленную подсказку без выражения.
- `22-second-level-cache/TASK-01.md` — в стартовом коде «после» стояла
  готовая аннотация `@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)`;
  заменена на `@Cache(usage = ...)` + TODO.
- `22-second-level-cache/TASK-05.md` — то же на поле `genres`;
  заменено на `@Cache(usage = ...)` + TODO.
- `22-second-level-cache/TASK-08.md` — стартовый код показывал целевое
  состояние (TRANSACTIONAL) с пометкой TODO; заменено на актуальное
  состояние (READ_WRITE) + TODO «сменить на TRANSACTIONAL» (значение
  цели и так задано текстом задания).

### 3. Формат заданий (нарушений осталось 0 из 270)
- Темы 15–20 (60 файлов): отклонение от эталонного формата
  `PROJECT_SPEC.md` — старый H1 («Тема 15, задание 01» / «TASK-01. …»),
  строки «Тема: … Сложность: N/10.» вместо буллетов, H2-разделы
  («Что делать», «Как проверить», «Критерии», «Подсказка»), отсутствовала
  секция «Стартовый код». Нормализовано: H1 «# Задание NN. <название>»,
  буллеты «Тема/Difficulty/Что нужно сделать/Стартовый код/Тест для
  проверки/Критерий приёмки/Подсказка (не решение)», код-скелет вынесен
  в «Стартовый код»; у заданий без кодового блока (14) добавлен
  комментарий-подсказка без решения.
- Темы 01–20 (200 файлов): `Difficulty: N` приведено к эталонному
  `Difficulty: N/10` (темы 21–27 уже были в этом формате).
- Итоговая проверка: 270/270 файлов соответствуют эталонному формату;
  Difficulty во всех темах строго возрастает 1–10.

### 4. Команды тестов
- `verify-links.sh`: проверено 270 ссылок `mvn -Dtest=…`, ошибок 0.
- Сверка «задание ↔ тест»: каждая команда ссылается на свой
  `TASKNNTest` в пакете `com.example.jpalab.tasks.tNN` — расхождений 0.

### 5. Границы тем (проверено, нарушений нет)
- Темы 01–04: без Specification/Criteria/Querydsl.
- Тема 12: без `@Lock`/пессимистичной блокировки и soft delete.
- Тема 19: self-invocation — только средство в 19.10, не объект изучения
  (плановая тема 32 при создании не должна дублировать 19.10 — закреплено
  в границах `PROJECT_SPEC.md`).
- Тема 21: без second-level cache. Тема 25: без `@Modifying`.
  Тема 26: без `@BatchSize` как лечения N+1. Тема 27: без Auditing/@Version.
- Запрещённые темы (Querydsl, Testcontainers, уровни изоляции,
  query cache, event listeners, Flyway) в репозитории отсутствуют.

### 6. Документация
- `README.md`: обновлён счётчик тем (19→27) и заданий (190→270),
  таблица тем дополнена строками 20–27, «Следующие шаги» — новый план
  28–35.
- `PROJECT_SPEC.md`: скоуп 01–27, раздел «Эталонный список тем 01–27»,
  «Планируемые оставшиеся темы» (28–35, из них 34/35 опциональные),
  «Границы тем, чтобы избежать дублей» (добавлены границы темы 27 и
  плановой темы 32 против 19.10), «Важное» (27 тем × 10 = 270);
  ссылки на устаревший план (Querydsl=27, изоляция=28, query cache=29,
  soft delete=31, маппинг коллекций=32) заменены.

### 7. Чистота
- `answers/` отсутствует; markdown-решений нет.
- Временные файлы аудита удалены; working tree содержит только
  исправленные задания и документацию.

## Создание темы 28 (Dirty checking и snapshot)

- Создано: `tasks/28-dirty-checking/README.md` + `TASK-01.md` …
  `TASK-10.md`; тесты `src/test/java/com/example/jpalab/tasks/
  28-dirty-checking/TASK01Test.java` … `TASK10Test.java` (пакет
  `com.example.jpalab.tasks.t28`).
- Артефакт темы: `@Service com.example.jpalab.service.
  DirtyCheckingService` (бин `dirtyCheckingService`, 10 методов,
  создаёт студент; задания накопительные). Решения НЕ создавались:
  рабочая реализация использовалась ТОЛЬКО для проверки зелёной
  линии и сразу удалена (до/после: 10/10 красный; с реализацией:
  10/10 зелёный).
- Все 10 поведенческих фактов темы проверены экспериментально до
  написания тестов (Hibernate 6.4.4 / Spring Boot 3.2 / H2):
  - два dirty-поля — ровно один UPDATE на сущность;
  - detached без merge — 0 UPDATE, БД не тронута, в памяти
    «изменение» есть;
  - detached + merge — один UPDATE;
  - rollback — flush не выполняется, dirty-UPDATE не записывается
    (0 DML);
  - `em.clear()` до flush — snapshot выброшен, 0 UPDATE;
  - `em.flush()` + `em.clear()` — UPDATE уже выполнен, 1 UPDATE,
    значение закоммичено;
  - readOnly (`@Transactional(readOnly = true)`) — dirty checking
    отключён: UPDATE-выражение НЕ ВЫПОЛНЯЕТСЯ вовсе, исключений
    нет, БД не меняется;
  - 3 загруженных товара, 2 изменённых — ровно 2 UPDATE (чистый
    без разницы со snapshot не даёт DML);
  - сеттер с тем же значением, что в БД — 0 UPDATE (сравнение
    значений, а не учёт сеттеров);
  - два изменения с промежуточным flush — 2 UPDATE: flush обновляет
    snapshot, второе изменение — новая разница; native-SELECT между
    flush в той же транзакции видит первую цену, итог БД — вторая.
- Границы соблюдены: без дублей темы 11 (состояния/identity map),
  темы 25 (порядок ActionQueue), темы 21 (чтение/identity map),
  темы 12 (механика @Version — UPDATE содержит version-проверку, но
  значения версии не проверяются); без bulk `@Modifying` (тема 09).
- `verify-links.sh`: 280 ссылок, ошибок 0.

## Создание темы 29 (LAZY proxy vs LAZY collection)

- Создано: `tasks/29-lazy-proxy-vs-collection/README.md` + `TASK-01.md` …
  `TASK-10.md`; тесты `src/test/java/com/example/jpalab/tasks/
  29-lazy-proxy-vs-collection/TASK01Test.java` … `TASK10Test.java`
  (пакет `com.example.jpalab.tasks.t29`).
- Артефакт темы: `@Service com.example.jpalab.service.LazyLoadingService`
  (бин `lazyLoadingService`, 10 методов, создаёт студент; задания
  накопительные). Решения НЕ создавались: рабочая реализация
  использовалась ТОЛЬКО для проверки зелёной линии и сразу удалена
  (до/после: 10/10 красный; с реализацией: 10/10 зелёный).
- Все поведенческие факты темы проверены экспериментально до
  написания тестов (Hibernate 6.4.4 / Spring Boot 3.2 / H2):
  - `em.find(Product)` — 1 SELECT `products`, 0 SELECT `categories`
    (proxy по FK, неинициализирован);
  - первый доступ к свойству прокси — ровно 1 SELECT `categories`,
    прокси остаётся тем же объектом, становится инициализированным;
  - `em.getReference` — 0 SQL, прокси неинициализирован; SELECT —
    только при первом доступе к свойству;
  - `proxy.getId()` — 0 SQL и БЕЗ инициализации (в т.ч. на detached);
  - `em.find(Category)` — 1 SELECT `categories`, 0 SELECT
    `products`; коллекция — `PersistentCollection`,
    `wasInitialized() == false`;
  - первое использование коллекции (`size()`) — 1 SELECT
    `products` (даже пустая коллекция стоит один SELECT),
    `wasInitialized() == true`; повторное `size()` — 0 SQL;
  - вне транзакции: свойство неинициализированного прокси и
    `size()` неинициализированной коллекции —
    `LazyInitializationException`, SQL при этом не выполняется;
    обращение к ПОЛЮ (`getCategory()` / `getProducts()`) исключений
    не даёт в обоих случаях;
  - ВАЖНО (ловушка задания 10): если целевая строка прокси
    загружена в ту же сессию (find(product) + find(categoryId) в
    одной транзакции), Hibernate сопоставляет прокси с загруженной
    инстанцией — после транзакции `getName()`/`getId()` через прокси
    работают БЕЗ SQL и исключений, `isUninitialized()` == false,
    `product.getCategory()` возвращает саму загруженную инстанцию;
    LAZY-коллекция такого «спасения» не имеет — `size()` после
    закрытия сессии всё равно LIE.
- Границы соблюдены: без дублей базового маппинга тем 05/06, N+1
  (тема 23), модификаций коллекций (тема 24: там — Hibernate
  Statistics + DTO-отчёты + add/remove/merge; здесь — SqlCapture по
  таблицам + прямые факты wasInitialized/isUninitialized +
  proxy-vs-collection), identity map (тема 21).
- API стека (Hibernate 6.4): состояния «инициализирован/нет» —
  `HibernateProxy.getHibernateLazyInitializer().isUninitialized()`
  и `PersistentCollection.wasInitialized()` (`ProxyHelper` и
  `HibernateProxy.isInitialized()` из Hibernate 5 в 6.4 отсутствуют).
- `verify-links.sh`: 290 ссылок, ошибок 0.

### Создание темы 30: merge() и detached entity

- `tasks/30-merge-detached/README.md` + `TASK-01.md`…`TASK-10.md`;
  тесты `src/test/java/com/example/jpalab/tasks/30-merge-detached/`.
- Артефакт студента: `MergeService` (бин `mergeService`), 10 методов.
- Сценарии 1:1: детэйчед-изменение без merge не сохраняется; merge
  возвращает управляемую копию (не тот объект, `contains(копия)==true`);
  оригинал после merge detached (изменение копии commit'ом
  сохраняется, изменение оригинала — нет); merge делает SELECT только
  если строки нет в контексте (find + merge — 1 SELECT, merge без
  find — 2); merge без изменений — 1 SELECT + 0 UPDATE (версия не
  смещается); persist(new) — INSERT, активизация инстанса, vs
  merge(new) — INSERT, другой инстанс, id в исходном объекте null;
  persist(existing) — EntityExistsException; save() маршрутизация
  (new → persist, detached → merge); ловушка: изменение оригинала
  после merge теряется, повторный merge оригинала —
  OptimisticLockException (устаревший @Version), спасение — em.find
  + повторное применение.
- Факты, подтверждённые экспериментально (Hibernate 6.4.4, H2):
  `merge(detached)` с изменениями — 1 SELECT + 1 UPDATE (UPDATE c
  проверкой `where id=? and version=?`); без изменений — 1 SELECT +
  0 UPDATE, версия не смещается; `merge` после `em.find` той же
  строки в той же tx — 0 доп. SELECT, возвращается уже управляемый
  инстанс (оригинал из контекста исключается);
  `persist(existing)` — `EntityExistsException` (причина
  `PersistentObjectException`);
  `SimpleJpaRepository.save`: без id → persist (тот же инстанс, id
  ставится в переданный объект, 1 INSERT 0 SELECT), с id → merge
  (новый инстанс, 1 SELECT 1 UPDATE);
  повторный `em.merge` оригинала с устаревшим `@Version` —
  `jakarta.persistence.OptimisticLockException` (причина
  `org.hibernate.StaleObjectStateException`) при загрузке строки,
  1 SELECT, 0 UPDATE; «спасение» потерянного изменения — только
  `em.find` + повторное применение (1 SELECT + 1 UPDATE).
- Границы соблюдены: без дубля жизненного цикла (тема 11: там
  persist/remove/clear, здесь — merge-семантика и копии), dirty
  checking (тема 28: там — сравнение со снапшотом и flush, здесь —
  что делает merge из-за сессии), first-level cache (тема 21: там —
  find/getReference/identity map, здесь — эффект merge на уже
  загруженную строку), flush/ActionQueue (тема 25: там — порядок
  действий очереди, здесь — SELECT/UPDATE самого merge).
- `verify-links.sh`: 300 ссылок, ошибок 0.

## Создание темы 31: orphanRemoval vs cascade = REMOVE

- Файлы: `tasks/31-orphan-removal-vs-cascade/README.md` +
  `TASK-01.md`…`TASK-10.md`; тесты
  `src/test/java/com/example/jpalab/tasks/31-orphan-removal-vs-cascade/`
  (пакет `com.example.jpalab.tasks.t31`), 10 тестовых классов.
- Стартовый код (не решение): 4 сущности в `src/main/java` —
  `com.example.jpalab.entity.orphan.OrphanParent/OrphanChild`
  (таблицы `orphan_parents`, `orphan_children`) и
  `com.example.jpalab.entity.cascade.CascadeParent/CascadeChild`
  (таблицы `cascade_parents`, `cascade_children`).
  `OrphanParent.children`: `@OneToMany(mappedBy = "parent",
  cascade = {PERSIST, MERGE}, orphanRemoval = true)` — без REMOVE;
  `CascadeParent.children`: `@OneToMany(mappedBy = "parent",
  cascade = REMOVE)` — без orphanRemoval. Маппинг не менять — это
  объект изучения.
- Артефакт студента: `OrphanCascadeService` (бин
  `orphanCascadeService`), 10 методов.
- Сценарии 1:1: вынимание ребёнка из коллекции (orphanRemoval — 1
  DELETE сироты, cascade = REMOVE — 0 DML, FK цела); em.remove
  родителя (оба механизма — N DELETE детей + 1 DELETE родителя);
  замена ребёнка (orphanRemoval — DELETE старого + INSERT нового,
  cascade = REMOVE — старый жив, новый transient не сохраняется);
  clear() (orphanRemoval — N DELETE, cascade = REMOVE — 0 DML);
  прямое сравнение при удалении родителя (итог идентичен); ловушка:
  матрица [f1..f6] = [true, true, true, true, true, false].
- Факты, подтверждённые экспериментально (Hibernate 6.4.4, H2):
  orphan-удаление — всегда физический DELETE, UPDATE с обнулением FK
  не вырабатывается ни в одном сценарии; в этом стеке сам по себе
  `orphanRemoval = true` PERSIST/MERGE не подразумевает (transient-дети
  нового родителя без явного PERSIST в маппинге не сохраняются —
  поэтому в стартовом коде PERSIST/MERGE указаны явно);
  `cascade = REMOVE` не включает PERSIST — transient-ребёнок в
  коллекции без явного persist не вставляется (id остаётся null).
- Границы соблюдены: без дубля темы 24 (collections lazy
  modification: там — механика изменения LAZY-коллекций и стоимость
  SQL, здесь — разница в судьбе строк детей у двух маппингов),
  темы 25 (flush/ActionQueue: там — порядок DML, здесь —
  присутствие/отсутствие DELETE и состояние БД), темы 06 (one-to-
  many: базовый маппинг), темы 29 (LAZY семантика не изучается),
  темы 11 (lifecycle: состояния сущностей не объект изучения).
- `verify-links.sh`: 310 ссылок, ошибок 0.

## Создание темы 32: @Transactional: self-invocation

- Файлы: `tasks/32-transactional-self-invocation/README.md` +
  `TASK-01.md`…`TASK-10.md`; тесты
  `src/test/java/com/example/jpalab/tasks/32-transactional-self-invocation/`
  (пакет `com.example.jpalab.tasks.t32`), 10 тестовых классов.
- Артефакт студента: `com.example.jpalab.service.SelfInvocationService`
  (бин `selfInvocationService`), `@Service`, поля `@PersistenceContext
  EntityManager em` + `@Autowired @Lazy SelfInvocationService self`
  (самовнедрённый прокси); 12 методов (10 заданий; помощники
  `workInTx`, `privateWork`, `innerRequiresNew`); декларативные
  `@Transactional`, persist — `Category` (таблица `categories`);
  флаги транзакции — `TransactionSynchronizationManager` внутри
  методов.
- Сценарии 1:1: внешний вызов @Transactional public-метода —
  транзакция создаётся (внутри `isActualTransactionActive()` == true,
  после возврата — commit, строка в БД); self-invocation через `this`
  — транзакции нет (`TransactionRequiredException` на persist, 0
  SQL); тот же метод через самовнедрённый прокси (`self.`) —
  транзакция создаётся (контраст в одном отчёте);
  `@Transactional` на private-методе — CGLIB не перехватывает,
  транзакции нет; REQUIRED внутри открытой tx теста —
  присоединение (строка умирает вместе с внешним rollback);
  REQUIRES_NEW внутри открытой tx теста — своя физическая (строка
  переживает внешний rollback); RuntimeException — 1 INSERT в SQL +
  rollback (строки нет); checked-исключение — дефолт: коммит
  (строка есть); `rollbackFor = Exception.class` — откат по checked
  (строки нет); ловушка — `this.innerRequiresNew(...)` (REQUIRES_NEW
  обойдён self-invocation): при сбое внешней откатываются ОБЕ строки
  (2 INSERT в SQL, 0 в БД), хотя при вызове через прокси «изолированная»
  пережила бы rollback.
- Факты, подтверждённые экспериментально (Hibernate 6.4.4, Spring
  Boot 3.2, H2): self-invocation и private-вызов дают
  `isActualTransactionActive() == false` и
  `jakarta.persistence.TransactionRequiredException` на `em.persist`
  (0 SQL); REQUIRED внутри чужой tx не коммитит сам (строка умирает с
  внешним `setRollbackOnly`), REQUIRES_NEW — commit по возврату
  переживает внешний rollback; unchecked-исключение откатывает
  (INSERT в SQL есть, строки в БД нет), checked по умолчанию —
  коммит (строка есть), `rollbackFor` перевешивает (строки нет);
  REQUIRES_NEW через `this` молча деградирует до «внутри внешней» —
  без исключений и логов. Рефлексия `TaskTestSupport.invoke`
  RuntimeException транслирует как есть, checked оборачивает в
  `AssertionError` (причина — в `getCause()`).
- Эталонная реализация (временно в `src/main`, затем удалена):
  10/10 зелёных; без неё 10/10 красных (нет бина);
  полный прогон 320 тестов: 317F/3E = базовая линия + 10 новых
  красных, регрессий нет.
- Границы: не дублирует тему 19 (транзакции: там — семантика
  propagation/rollback на бизнес-методах при внешней tx из теста;
  здесь — механизм AOP-прокси и observation изнутри бина), темы 11
  (lifecycle), темы 25 (flush/ActionQueue — числа INSERT лишь
  сопутствующая проверка); без `@Lock`, без уровней изоляции, без
  `noRollbackFor`/`MANDATORY`/`NESTED`.
- `verify-links.sh`: 320 ссылок, ошибок 0.
