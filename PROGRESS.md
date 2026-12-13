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
- Тем: 45
- TASK-файлов: 440 (+ 60 CASE-файлов темы 45)
- Тестовых классов: 500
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
- mvn test (после темы 33): Tests run: 330, Failures: 327, Errors: 3,
  Skipped: 0 — та же корректная красная линия + 10 новых красных
  тестов темы 33 (бина 'bulkOperationsService' нет).
- mvn test (после темы 34): Tests run: 340, Failures: 337, Errors: 3,
  Skipped: 0 — та же корректная красная линия + 10 новых красных
  тестов темы 34 (методов фрагмента нет в прокси ProductRepository:
  «Задание не реализовано»).
- mvn test (после темы 35): Tests run: 350, Failures: 347, Errors: 3,
  Skipped: 0 — та же корректная красная линия + 10 новых красных
  тестов темы 35 (бина 'keysetPaginationService' нет).
- mvn test (после темы 36): Tests run: 360, Failures: 357, Errors: 3,
  Skipped: 0 — та же корректная красная линия + 10 новых красных
  тестов темы 36 (бина 'productItemsSyncService' нет); 3 errors —
  та же базовая линия тем 17/18. Стартовый код темы 36: сущность
  `ProductItem` (таблица `product_items`: id, name, `position`,
  `@ManyToOne(LAZY) Product`), добавленное поле `Product.items`
  (`@OneToMany(mappedBy = "product", cascade = ALL,
  orphanRemoval = true)`, `@Builder.Default`), DTO `ProductItemDto`
  (record: id, name), `ProductItemsSyncResult` (record: created,
  updated, deleted, ignored), пустой `ProductItemRepository`.
  Репо не содержит решений темы 36 и не содержит раскрытых решений
  ни по одной теме.
- mvn test (после темы 37): Tests run: 370, Failures: 367, Errors: 3,
  Skipped: 0 — та же корректная красная линия + 10 новых красных
  тестов темы 37 (бина 'orderAggregateService' нет); 3 errors —
  та же базовая линия тем 17/18. Стартовый код темы 37: enum
  `OrderStatus` (NEW/CONFIRMED/CANCELLED), сущность `OrderItem`
  (таблица `order_items`: id, `@ManyToOne(LAZY) Product`, quantity,
  price, `@ManyToOne Order`), изменённая сущность `Order` (product
  стал nullable; добавлены поля status, totalAmount, items
  `@OneToMany(mappedBy = "order", cascade = ALL, orphanRemoval =
  true)`), DTO `OrderItemDto` (record: id, productId, quantity,
  price), `OrderItemsSyncResult` (record: created, updated, deleted,
  ignored), пустой `OrderItemRepository`. Репо не содержит решений
  темы 37 и не содержит раскрытых решений ни по одной теме.
- mvn test (после темы 38): Tests run: 380, Failures: 377, Errors: 3,
  Skipped: 0 — та же корректная красная линия + 10 новых красных
  тестов темы 38 (бина 'softDeleteUniqueService' нет); 3 errors —
  та же базовая линия тем 17/18. Стартовый код темы 38: сущность
  `User` (таблица `users`: id, email UNIQUE nullable, username
  UNIQUE NOT NULL, deleted — без `@SQLDelete`/`@Where`), сущность
  `UserSubscription` (таблица `user_subscriptions`: id, `@ManyToOne
  (LAZY) User` (FK `user_id` UNIQUE), plan), `UserRepository`
  (`findByEmail`/`findByUsername` — видят и удалённые строки),
  `UserSubscriptionRepository` (`findByUserId`). Репо не содержит
  решений темы 38 и не содержит раскрытых решений ни по одной теме.
- mvn test (после темы 39): Tests run: 390, Failures: 387, Errors: 3,
  Skipped: 0 — та же корректная красная линия + 10 новых красных
  тестов темы 39 (бина 'optimisticRetryService' нет); 3 errors —
  та же базовая линия тем 17/18. Стартовый код темы 39: сущность
  `IdempotencyRecord` (таблица `idempotency_records`: id,
  `op_key` UNIQUE NOT NULL, `result`), `IdempotencyRecordRepository`
  (`findByKey`); сущность `OperationLog` (таблица `operation_logs`:
  id, `product_id` — обычное `Long` без JPA-ассоциации/FK — побочный
  эффект фиксируется независимо и не откатывается вместе с основной
  транзакцией, `kind`, `amount`), `OperationLogRepository`
  (`findByProductId`); конкурентные сценарии — на существующем
  `Product` (с `@Version`) и коллекции `items` (`ProductItem`).
  Репо не содержит решений темы 39 и не содержит раскрытых решений
  ни по одной теме.
- mvn test (после темы 40): Tests run: 400, Failures: 397, Errors: 3,
  Skipped: 0 — та же корректная красная линия + 10 новых красных
  тестов темы 40 (бина 'stockReserveService' нет); 3 errors —
  та же базовая линия тем 17/18. Стартовый код темы 40: нового
  маппинга/таблиц нет — сценарии на существующей сущности `Product`
  (`stockQuantity`, `@PositiveOrZero`, тема 12); артефакт студента —
  сервис `com.example.jpalab.service.StockReserveService` (бин
  `stockReserveService`, стартовый код в TASK-01) + два метода
  `ProductRepository` (сигнатуры — в TASK-01/TASK-05):
  `findForReserve(Long)` (PESSIMISTIC_WRITE, задание 01) и
  `findReserveRead(Long)` (PESSIMISTIC_READ, задание 05). Репо не
  содержит решений темы 40 и не содержит раскрытых решений ни по
  одной теме.
- mvn test (после темы 41): Tests run: 410, Failures: 407, Errors: 3,
  Skipped: 0 — та же корректная красная линия + 10 новых красных
  тестов темы 41 (бина 'idempotentOperationsService' нет);
  3 errors — та же базовая линия тем 17/18. Стартовый код темы 41:
  новые UNIQUE-колонки `Product.externalSku` (`external_sku`,
  unique, length 64, nullable) и `Order.clientOrderId`
  (`client_order_id`, unique, length 64, nullable); готовые
  derived-запросы `ProductRepository#findByExternalSku(String)` и
  `OrderRepository#findByClientOrderId(String)` (инфраструктура
  get-or-create, аналог `findByKey` темы 39). Артефакт студента —
  сервис `com.example.jpalab.service.IdempotentOperationsService`
  (бин `idempotentOperationsService`, стартовый код в TASK-01).
  Репо не содержит решений темы 41 и не содержит раскрытых решений
  ни по одной теме.
- mvn test (после темы 42): Tests run: 420, Failures: 417, Errors: 3,
  Skipped: 0 — та же корректная красная линия + 10 новых красных
  тестов темы 42 (бина 'outboxService' нет); 3 errors — та же
  базовая линия тем 17/18. Стартовый код темы 42: сущность
  `OutboxEvent` (таблица `outbox_events`: id, `event_id` UNIQUE NOT
  NULL, `type`, `aggregate_id` — обычное `Long` без FK (как
  `OperationLog.productId` темы 39), `payload`, `status`
  (PENDING/PROCESSED), `created_at`, `processed_at`),
  `OutboxEventRepository` (`findByEventId`/`findByStatus` — без
  ORDER BY: упорядоченный poll-запрос — артефакт студента,
  задание 09). Обработка (доставка) события — в существующий журнал
  `OperationLog` (тема 39); заказы — на существующем агрегате
  Order/OrderItem (тема 37). Артефакт студента — сервис
  `com.example.jpalab.service.OutboxService` (бин `outboxService`,
  стартовый код в TASK-01). Репо не содержит решений темы 42 и не
  содержит раскрытых решений ни по одной теме.
- mvn test (после темы 43): Tests run: 430, Failures: 427, Errors: 3,
  Skipped: 0 — та же корректная красная линия + 10 новых красных
  тестов темы 43 (бина 'orderVersionService' нет); 3 errors — та же
  базовая линия тем 17/18. Стартовый код темы 43: поле `@Version`
  `orders.version` у `Order` и `@Version` `order_items.version` у
  `OrderItem` (INSERT → 0, UPDATE строки → +1). Артефакт студента —
  сервис `com.example.jpalab.service.OrderVersionService` (бин
  `orderVersionService`, стартовый код в TASK-01). Репо не содержит
  решений темы 43 и не содержит раскрытых решений ни по одной теме.
- mvn test (после темы 44): Tests run: 440, Failures: 437, Errors: 3,
  Skipped: 0 — та же корректная красная линия + 10 новых красных
  тестов темы 44 (бина 'productBatchService' нет); 3 errors — та же
  базовая линия тем 17/18. Артефакт студента — репозиторий
  `ProductBatchRepository` (5 @Modifying-методов) + сервис
  `com.example.jpalab.service.ProductBatchService` (бин
  `productBatchService`, 10 методов, `TransactionTemplate`,
  `@PersistenceContext EntityManager`; стартовый код в TASK-01). Репо
  не содержит решений темы 44 и не содержит раскрытых решений ни по
  одной теме.
- mvn test (после темы 45): Tests run: 450, Failures: 444, Errors: 6,
  Skipped: 0 — та же корректная красная линия + 10 новых красных
  тестов темы 45 (формат scenario debugging: кейс красный до
  исправления заложенного бага и зелёный после; 3 из 10 падают с
  error — CASE01 контекст не стартует без @Id, CASE09/CASE10 —
  исключения рантайма). 3 базовых error тем 17/18 (t17.03/t17.04/
  t18.02) — без изменений, регрессий нет.
- mvn test (после кейсов 11–20 темы 45): Tests run: 460,
  Failures: 450, Errors: 10, Skipped: 0 — та же корректная красная
  линия + ещё 10 красных тестов темы 45 (кейсы 11–20: 6 failures +
  4 errors — CASE11 колонка native-SQL, CASE14 контекст не стартует
  (@Column на POJO), CASE16 NPE в конвертере, CASE18 нет
  BI-таблицы меток). 10 error = базовые 3 тем 17/18 + 3 кейсов 01/
  09/10 + 4 кейсов 11/14/16/18; регрессий нет.
- mvn test (после кейсов 21–30 темы 45): Tests run: 470,
  Failures: 458, Errors: 12, Skipped: 0 — та же корректная красная
  линия + ещё 10 красных тестов темы 45 (кейсы 21–30: 8 failures +
  2 errors — CASE24 LazyInitializationException у LAZY-коллекции вне
  сессии, CASE29 LazyInitializationException при «утилизации» прокси
  AssertJ). 12 error = базовые 3 тем 17/18 + 7 кейсов 01/09/10/11/
  14/16/18 + 2 кейсов 24/29; регрессий нет. Зелёная линия кейсов
  21–30 подтверждена отдельно (10/10) и дефектные файлы восстановлены.
- mvn test (после кейсов 31–40 темы 45): Tests run: 480,
  Failures: 464, Errors: 16, Skipped: 0 — та же корректная красная
  линия + ещё 10 красных тестов темы 45 (кейсы 31–40: 6 failures +
  4 errors — CASE32 TransactionRequiredException (self-invocation),
  CASE34 NPE (EntityManager без @PersistenceContext), CASE38
  DataIntegrityViolationException (уникальный email), CASE40
  ObjectOptimisticLockingFailureException (lost update)). 16 error =
  базовые 3 тем 17/18 + 13 кейсов 01–40 (01/09/10/11/14/16/18/24/29/
  32/34/38/40); регрессий нет. Зелёная линия кейсов 31–40
  подтверждена отдельно (10/10) и дефектные файлы восстановлены.
- mvn test (после кейсов 41–50 темы 45): Tests run: 490,
  Failures: 471, Errors: 19, Skipped: 0 — та же корректная красная
  линия + ещё 10 красных тестов темы 45 (кейсы 41–50: 7 failures +
  3 errors — CASE41 нарушение UNIQUE (повторный вызов не
  идемпотентен), CASE46 LazyInitializationException (LAZY-поле за
  пределами сессии), CASE49 DataIntegrityViolationException
  (UNIQUE-индекс без фильтра)). 19 error = базовые 3 тем 17/18 +
  13 кейсов 01–40 + 3 кейсов 41/46/49; регрессий нет. Зелёная линия
  кейсов 41–50 подтверждена отдельно (10/10) и дефектные файлы
  восстановлены.
- mvn test (после кейсов 51–60 темы 45): Tests run: 500,
  Failures: 478, Errors: 22, Skipped: 0 — та же корректная красная
  линия + ещё 10 красных тестов темы 45 (кейсы 51–60: 7 failures +
  3 errors — CASE51 нарушение FK (bulk-DELETE обходит cascade/
  orphanRemoval), CASE55 нарушение UNIQUE email («копия» вместо
  restore), CASE58 нарушение UNIQUE client_order_id (повторный
  запрос не идемпотентен)). 22 error = базовые 3 тем 17/18 + 13
  кейсов 01–40 + 3 кейсов 41/46/49 + 3 кейсов 51/55/58; регрессий
  нет. Зелёная линия кейсов 51–60 подтверждена отдельно (10/10) и
  дефектные файлы восстановлены.

## План завершения
- [x] Тема 28: Dirty checking и snapshot
- [x] Тема 29: LAZY proxy vs LAZY collection
- [x] Тема 30: merge() и detached entity
- [x] Тема 31: orphanRemoval vs cascade = REMOVE
- [x] Тема 32: @Transactional: self-invocation
- [x] Тема 33: Bulk operations и persistence context
- [x] Тема 34: Custom repository implementations (опциональная тема)
- [x] Тема 35: Keyset pagination — опционально
- [x] Тема 36: Collection synchronization from DTO
- [x] Тема 37: Aggregate consistency: Order и OrderItems
- [x] Тема 38: Soft delete и уникальные ограничения
- [x] Тема 39: Optimistic retry и идемпотентность
- [x] Тема 40: Пессимистичная блокировка: reserve stock
- [x] Финальный аудит и README
- [x] Тема 45: кейсы 01–20 (scenario debugging)
- [x] Тема 45: кейсы 21–30 (scenario debugging, третья десятка)
- [x] Тема 45: кейсы 31–40 (scenario debugging, четвёртая десятка)
- [x] Тема 45: кейсы 41–50 (scenario debugging, пятая десятка)
- [x] Тема 45: кейсы 51–60 (scenario debugging, шестая десятка)

## Следующий шаг
Тема 45 расширена до кейсов 01–60. Дальше — студент находит и
исправляет баги: красная линия 500 тестов, 478 красных + 22 ошибки
(базовые 3 ошибки тем 17/18 + 464F/13E кейсов 01–40 + 7F/3E кейсов
41–50 + 7F/3E кейсов 51–60).

## Финальный аудит после добавления темы 36 (360 заданий)
- Структура: 36 папок `tasks/` × (10 TASK-01…10 + README.md) и 36 папок тестов × 10
  TASKXXTest.java — подтверждено счётчиком: 360 / 360; наборы папок в `tasks/` и
  `src/test/.../tasks/` совпадают; ни одного файла не не хватает.
- Дубли (все 360 заданий): идентичные сигнатуры starter-методов — 0 совпадений между
  темами; формулировки «Что нужно сделать» — 0 совпадений. H1 без номера задания —
  2 осознанных совпадения (не дубли: разные методы, тесты и формулировки):
  - 02/TASK-05 ↔ 03/TASK-03 «Проекция в Object[]» — одна проекционная конструкция
    через JPQL и native SQL (методы `idNamePriceAbove` / `nativeIdNamePriceAbove`);
    повтор логических запросов тем 01–04 в разных формах — устоявшийся приём проекта;
  - 19/TASK-06 ↔ 32/TASK-09 «rollbackFor: откат по checked-исключению» — один и тот же
    факт JPA, но разные артефакты: `ProductService.adjustStock` + `OverstockLimitException`
    + UPDATE склада (тема 19,Difficulty 6) против `SelfInvocationService.rollbackForChecked`
    + `Exception` + INSERT категории (тема 32, Difficulty 9); в теме 32 пара 08/09
    построена как построчный контраст «дефолт vs rollbackFor» и подводит к ловушке 32/10.
- Решения: `answers/` отсутствует; во всех starter-блоках — только сигнатуры, TODO и
  `UnsupportedOperationException`, тел реализации нет; в подсказках «(не решение)» полного
  готового решения нет (проверено по всем 36 темам).
- Исправлено при аудите (1 группа): в starter-комментариях темы 03 (TASK-03, TASK-07,
  TASK-09) в TODO-комментариях стояли полные тексты native-запросов — по прецеденту
  35/TASK-01/04 полные SQL-шаблоны убраны, оставлено однострочное описание требований
  («Что нужно сделать» полностью сохраняет контракт метода; на тесты не влияет).
- Документированные существующие решения дизайна (полные решения, оставлены как есть):
  темы 25/26/33/34 дают в тексте задания вспомогательные JPQL/native-запросы — фокус
  тем на механизмах (flush-очередь, батчинг, bulk, фрагменты репозитория), а не на
  написании запроса; подсказки 14/TASK-08 (фрагмент `q.select(cb.sum(...))`) и
  22/TASK-02/07 (однострочный доступ к Cache API) — частичные ссылки, не полные решения.
- README.md обновлён: таблица 36 тем (10 заданий / 10 тестов / difficulty 1–10),
  «Что внутри» и «Следующие шаги» — 360 заданий / 360 тестов, пометка об аудите.
- Красная линия: `mvn test` = Tests run: 360, Failures: 357, Errors: 3 (базовая линия
  тем 17/18: t17.TASK03/04, t18.TASK02), регрессий нет; 10/10 тестов темы 36 красные
  по ожидаемому признаку (нет бина `productItemsSyncService`).

## Финальный аудит (итог)
- Структура: 35 папок tasks/ по 10 TASK-XX.md (01–10) и 35 папок тестов по
  10 TASKXXTest.java — подтверждено счётчиком (350 / 350).
- Дубли: проверены все 350 заданий по трём критериям (идентичные
  сигнатуры методов в starter-блоках, H1-названия, формулировки
  «Что нужно сделать») — 0 совпадений между разными темами.
- Решения: answers/ отсутствует; во всех starter-блоках — только TODO / 
  требуемая сигнатура / UnsupportedOperationException; в подсказках
  «(не решение)» готовых выражений нет (исправлены подсказки
  35/TASK-01 и 35/TASK-04 — убраны готовые фрагменты JPQL/ORDER BY).
- README.md обновлён: таблица 35 тем (10 заданий / 10 тестов / difficulty
  1–10), раздел «Следующие шаги» — завершение создания курса.
- Красная линия сохранена: mvn test = 350 тестов, 347 failures + 3 errors
  (базовая линия тем 17/18), зелёных до реализации нет.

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

## Создание темы 33: Bulk operations и persistence context

- Файлы: `tasks/33-bulk-operations/README.md` +
  `TASK-01.md`…`TASK-10.md`; тесты
  `src/test/java/com/example/jpalab/tasks/33-bulk-operations/`
  (пакет `com.example.jpalab.tasks.t33`), 10 тестовых классов.
- Артефакты студента (создаёт сам, стартового кода нет): репозиторий
  `com.example.jpalab.repository.BulkPcProbeRepository` (наследует
  `JpaRepository<Product, Long>`, 6 @Modifying-методов: bulk UPDATE цены
  по категории (без флага / `clearAutomatically` / `flushAutomatically`),
  bulk DELETE по id (без флага / `clearAutomatically`), bulk DELETE по
  категории) и сервис
  `com.example.jpalab.service.BulkOperationsService` (бин
  `bulkOperationsService`, `@PersistenceContext EntityManager` +
  репозиторий + `TransactionTemplate`), 10 кумулятивных методов;
  сущности — стартовый код без изменений (`Category` 1—N `Product`,
  `Product` имеет `@Version` — построчные UPDATE/DELETE содержат
  version-guard, bulk — нет: тесты разделяют запросы по этому признаку).
- Сценарии 1:1: bulk UPDATE — изменение в БД одним запросом (rows == n,
  1 `update products` по `category_id`, 0 построчных); managed entity
  после bulk UPDATE — в памяти старая цена, `em.contains` == true,
  построчных UPDATE при коммите нет (stale == не грязный), bulk-значение
  переживает коммит; `clearAutomatically` (update) — старый экземпляр
  detached (contains false), повторный find — новый экземпляр с новыми
  данными; `flushAutomatically` — dirty-изменение (150) выгружено в БД
  ПЕРЕД bulk (250): в SQL построчный UPDATE (version-guard) раньше
  bulk-UPDATE, в БД 250 (bulk победил), в памяти 150; bulk DELETE —
  rows == n, 1 `delete from products` по `category_id`, 0
  `delete from categories`; «призрак» после bulk DELETE — contains true,
  поля на месте, строки в БД нет; bulk DELETE + clearAutomatically —
  призрака нет, повторный find — null; повторный em.find после bulk
  UPDATE — без clear: тот же экземпляр (identity) со старыми данными,
  с clear: новый экземпляр с новыми; коллекция родителя —
  инициализированная хранит старые managed-объекты (сумма 200 против
  500 в БД), неинициализированная после bulk делает новый SELECT —
  данные свежие (250); ловушка — решение «скидка» (inMemoryTotal < 300)
  принято по СТАРОЙ сумме 200, хотя в БД 1110 (обратная связь: в 5,5
  раз расхождение, ни исключений, ни логов).
- Факты, подтверждённые экспериментально (Hibernate 6.4.4, Spring Boot
  3.2, H2): bulk UPDATE/DELETE не трогают ни managed-экземпляры, ни
  `em.contains`; stale-экземпляр не «грязный» — построчных UPDATE при
  коммите нет; **JPQL bulk UPDATE auto-flush'ит dirty managed-экземпляры
  затронутой сущности даже БЕЗ flushAutomatically** (построчный UPDATE
  с version-guard стоит перед JPQL bulk-UPDATE) — флаг делает гарантию
  декларативной, а не случайной; `clearAutomatically` = `em.clear()`
  после bulk (contains false, новый find — новая идентичность);
  `flushAutomatically` = flush PC до bulk (bulk переписывает
  выгруженное dirty-изменение, в памяти оно не меняется); bulk DELETE
  не трогает родительские таблицы (0 `delete from categories`);
  LAZY-коллекция: инициализированная — stale-элементы, неинициализированная
  — свежий SELECT после bulk; bulk UPDATE не трогает `updated_at`/`version`.
- Эталонная реализация (временно в `src/main`, затем удалена):
  10/10 зелёных; без неё 10/10 красных (нет бина);
  полный прогон 330 тестов: 327F/3E = базовая линия + 10 новых
  красных, регрессий нет.
- Границы: НЕ дублирует тему 09 (@Modifying: там — сама механика
  bulk, первый UPDATE/DELETE, IN-параметры, обход cascade/@Version;
  здесь bulk — ЗОНД, объект изучения — состояние PC после bulk,
  задания 01/05 сознательно минимальны — вход в тему); темы 25
  (flush/ActionQueue: порядок «dirty → bulk» — только как семантика
  flushAutomatically, без изучения очереди); темы 28 (dirty checking:
  факт «stale == не грязный» — доказательство рассинхрона, не объект
  изучения); темы 21 (first-level cache: там — сама identity map, здесь
  кэш целенаправленно портится извне bulk-запросом); `em.refresh()`/
  ручной `em.clear()`, `@Lock`, уровни изоляции — вне темы (очистка —
  только через атрибут `@Modifying`).
- `verify-links.sh`: 330 ссылок, ошибок 0.

## Создание темы 34: Custom repository implementations

- Файлы: `tasks/34-custom-repository/README.md` +
  `TASK-01.md`…`TASK-10.md`; тесты
  `src/test/java/com/example/jpalab/tasks/34-custom-repository/`
  (пакет `com.example.jpalab.tasks.t34`), 10 тестовых классов.
- Артефакты студента (создаёт сам, стартового кода нет): интерфейс
  `com.example.jpalab.repository.ProductRepositoryCustom` (10
  сигнатур, по одной на задание, кумулятивно), класс
  `com.example.jpalab.repository.ProductRepositoryImpl`
  (`@Repository`, `@PersistenceContext EntityManager em`, для задания
  07 — `@Autowired @Lazy ProductRepository self`) и одна правка в
  стартовом `ProductRepository` — `ProductRepositoryCustom` в
  `extends` (существующие методы не трогаются). Сущности — стартовый
  код без изменений (`Category` 1—N `Product`). Методы студента вызываются
  через прокси `ProductRepository` (Spring Data делегирует
  методы Custom-интерфейса в бин-реализацию).
- Сценарии 1:1: 01 — провода конвенции: count-запрос через em,
  результат 3, ровно 1 select; 02 — ORDER BY по вычисленному
  выражению `price * stockQuantity` desc + setMaxResults (топ-2 по
  T34-A: [A3, A2]); 03 — скалярный агрегат с арифметикой
  `coalesce(sum(price * stock), 0)`: A = 80, B = 75, пустая = 0;
  04 — композиция двух запросов: avg (фаза 1) как параметр второго
  (строго выше среднего: A ⇒ [A3], B ⇒ [], пустая ⇒ []), ровно 2
  select; 05 — нативный запрос в реализации: em.createNativeQuery
  с именами колонок (`stock_quantity`, `category_id`) и join таблиц,
  A ⇒ [A3, A2, A1]; 06 — «максимум в каждой группе» в Java: один
  запрос скалярных кортежей (имя, цена, имя категории) +
  putIfAbsent-группировка (A ⇒ A3, B ⇒ B1 — связка 25 = 25 решается
  меньшим именем, пустая C не в ответе); 07 — фрагмент-«клей»: без
  собственного JPQL — пересечение собственных derived-методов
  `findByCategoryName` и `findByNameIn` (добавляет студент в
  ProductRepository) через самоинъекцию @Lazy; ровно 2 select;
  08 — GROUP BY + бизнес-скан с ранним выходом: id первой по
  возрастанию id категории с суммой >= порога (76 ⇒ A, 81 ⇒ null,
  75 ⇒ A), 1 select с group by; 09 — двухфазный «агрегат → детали»:
  group-by по (id категории, сумма) → детали победителя (A: 80 > 75
  ⇒ [A1, A2, A3]), ровно 2 select; 10 — ловушка: запись в
  fragment-методе без @Transactional молча теряется (проверено:
  stock 5 → 5, не 105); с @Transactional на методе реализации —
  1 select + 3 row-level update products (flush dirty-граф на
  commit), в БД 11/14/11, чужая категория не тронута.
- Фикстуры создаёт тест (не метод студента): категории T34-A/T34-B
  (и пустая T34-C), товары T34-A1 (10×1), T34-A2 (5×4), T34-A3
  (50×1), T34-B1 (25×1), T34-B2 (25×2); суммы по категориям
  A = 80, B = 75; очистка `delete ... where name like 'T34-%'` в
  @AfterEach. Тесты нетранзакционные (@SpringBootTest): SQL —
  SqlCapture вокруг вызова, БД — native-SELECT через JdbcTemplate.
- Факты, подтверждённые экспериментально (Hibernate 6.4.4, Spring
  Boot 3.2, H2): fragment-методы вызываются через прокси БЕЗ
  транзакции (isActualTransactionActive == false,
  isSynchronizationActive == false — прокси не оборачивает методы
  Custom-интерфейса, в отличие от derived/@Query); нетранзакционный
  JPQL SELECT молча работает (автокоммит-сессия на запрос, сессия
  закрывается после запроса — LAZY-прокси на возвращённых
  сущностях инициализировать нельзя, поэтому выбираются скаляры);
  запись без @Transactional теряется молча (em.find + изменение —
  без исключений, БД не меняется); @Transactional на методе
  ProductRepositoryImpl работает (CGLIB-прокси бина, коммит внутри
  вызова, flush-UPDATE попадают в окно SqlCapture); avg(price) в этом
  стеке возвращает Double (sum — BigDecimal): результат avg
  принимать как Number; самоинъекция @Lazy ProductRepository в
  фрагменте разрешает цикл зависимостей, derived-вызовы через self
  работают.
- Эталонная реализация (временно в `src/main`, затем удалена):
  10/10 зелёных; без неё 10/10 красных («Задание не реализовано» —
  метода нет в прокси); полный прогон 340 тестов: 337F/3E = базовая
  линия + 10 новых красных, регрессий нет.
- Границы: НЕ дублирует тему 01 (derived: имена — ингредиент
  задания 07, конвенция не изучается); тему 02 (JPQL @Query: HQL в
  коде фрагмента — не @Query-шаблон на интерфейсе); тему 03 (native:
  там nativeQuery = true в @Query, здесь em.createNativeQuery в
  реализации — другой механизм); тему 04 (GROUP BY: средство задач
  08/09, NULL-семантика/HAVING не изучаются); тему 10 (projections:
  новые формы проекций НЕ создаются — промежуточные Object[]-кортежи
  это позиции строк внутреннего запроса, наружу — сущности/Map/Long/
  int); тему 13 (Specifications: динамических предикатов нет); тему
  14 (Criteria API: CriteriaBuilder не используется); тему 23
  (N+1: «один запрос, а не цикл» — условие контракта на сложность
  в Java, без Statistics/fetch-стратегий); тему 33 (bulk: запись
  задания 10 — row-level UPDATE через dirty-checking, без
  @Modifying, реакция PC на внешний bulk не изучается).
- `verify-links.sh`: 340 ссылок, ошибок 0.

## Создание темы 35: Keyset pagination

- Файлы: `tasks/35-keyset-pagination/README.md` +
  `TASK-01.md`…`TASK-10.md`; тесты
  `src/test/java/com/example/jpalab/tasks/35-keyset-pagination/`
  (пакет `com.example.jpalab.tasks.t35`), 10 тестовых классов.
- Артефакт студента (создаёт сам, стартового кода нет):
  `com.example.jpalab.service.KeysetPaginationService` (бин
  `keysetPaginationService`, `@Service`, `@PersistenceContext
  EntityManager` + `TransactionTemplate`), 10 кумулятивных методов —
  по одному на задание. Сущности — стартовый код без изменений
  (`Category` 1—N `Product`; уникальные ключи курсоров — `p.id` и
  составная пара `(p.price, p.id)`).
- Сценарии 1:1: 01 — первая keyset-страница (ORDER BY id + LIMIT,
  без OFFSET); 02 — следующая страница `WHERE id > :lastId`
  (null-курсор = первая, курсор за концом — пустая страница, курсор
  строится не дублируется); 03 — hasNext без COUNT: «лишняя строка»
  (LIMIT size+1, один SELECT, `count(` запрещён); 04 — предыдущая
  страница: `id < :beforeId ORDER BY id DESC LIMIT size` + разворот в
  памяти; 05 — OFFSET-«близнец» (setFirstResult/setMaxResults —
  эталон «плохого» способа, ровно одно OFFSET в SQL); 06 —
  демонстрация стабильности в одной транзакции: keyset-страница до и
  после удаления строки до курсора ОДНАКОВАЯ, OFFSET-страница
  «сдвинулась» (дубль строки предыдущей страницы), 1 DELETE, строка
  физически удалена; 07 — составной курсор (цена, id): строго после
  пары — дизъюнкция `price > p OR (price = p AND id > i)` (ловушки:
  `price > :lastPrice` теряет хвост группы равных цен, `price >=`
  повторяет группу); 08 — обратный составной курсор (строгое «перед»
  — обратная дизъюнкция, ORDER BY desc + разворот); 09 — полная
  итерация категории по составному курсору: каждый товар ровно один
  раз (группы равных цен пересекают границы страниц), без OFFSET;
  10 — deep-link: OFFSET только в РАЗОВОМ сэйке на курсор
  (последняя строка предыдущей страницы), данные — keyset-выборкой
  без OFFSET; результат == OFFSET-странице (итоговое сравнение с
  Pageable-механикой).
- Фикстуры создаёт тест (не метод студента): изолированная категория
  T35-CAT, товары T35-P01…T35-P10 (в заданиях 07/08/09 — с группами
  равных цен 10/20/30/40/50); очистка `delete ... where name like
  'T35-%'` в @AfterEach. Все методы студента принимают `categoryName`
  — страницы считаются в пределах категории. Тесты нетранзакционные
  (@SpringBootTest): SQL — SqlCapture вокруг вызова, ожидаемый
  порядок — native-JOIN через JdbcTemplate.
- Факты, подтверждённые экспериментально (Hibernate 6.4.4, Spring
  Boot 3.2, H2): `setMaxResults` → `limit ?`; `setFirstResult` →
  `limit ? offset ?` (нижнее «offset» в SQL — по нему тесты
  отличают OFFSET-страницу от keyset); keyset-страница — `... id > ?
  order by ... limit ?` без OFFSET; `em.remove` + последующие JPQL-
  чтения в одной транзакции — auto-flush DELETE перед запросом,
  перечитывание видит удаление; `select p.id` — `List<Long>`.
- Эталонная реализация (временно в `src/main`, затем удалена):
  10/10 зелёных; без неё 10/10 красных (нет бина); полный прогон
  350 тестов: 347F/3E = базовая линия + 10 новых красных,
  регрессий нет.
- Границы: НЕ дублирует тему 08 (Page/Slice/Pageable: API
  Page/Slice/PageRequest не используется — изучается SQL-механика
  ПОД Pageable (LIMIT/OFFSET) и её keyset-альтернатива; count-запросы
  ради totalElements и N+1 внутри страницы — не тема); тему 13
  (Specifications: динамические предикаты не строятся — курсор это
  обычный именованный параметр); тему 23 (N+1: fetch-стратегии и
  замеры «1+N» отсутствуют — все запросы плоские, скалярные id);
  тему 34 (Custom repository: артефакт — сервис с JPQL, не
  фрагменты репозитория).
- `verify-links.sh`: 350 ссылок, ошибок 0.

## Создание темы 36: Collection synchronization from DTO

### Текущая задача
Добавить тему 36: Collection synchronization from DTO.

### Статус темы 36
- [x] README.md
- [x] TASK-01.md … TASK-10.md
- [x] TASK01Test.java … TASK10Test.java
- [x] mvn test

### Следующий шаг
Провести финальный аудит после добавления темы 36.

### Детали
- Файлы: `tasks/36-collection-synchronization/README.md` +
  `TASK-01.md`…`TASK-10.md`; тесты
  `src/test/java/com/example/jpalab/tasks/36-collection-synchronization/`
  (пакет `com.example.jpalab.tasks.t36`), 10 тестовых классов.
- Артефакт студента (создаёт сам, минимальный starter в TASK-01):
  `com.example.jpalab.service.ProductItemsSyncService` (бин
  `productItemsSyncService`, `@Service`), накопительный: задания
  01–08 — один метод `synchronizeItems(Long productId,
  List<ProductItemDto> incomingItems) → ProductItemsSyncResult`;
  задания 09–10 — `Object[] detachedItemsModification(Long,
  List<ProductItemDto>)` и `Object[] naiveReplaceAll(Long,
  List<ProductItemDto>)` (демонстрация ловушек с отчётом).
- Стартовый код (main, без решений): сущность `ProductItem` (таблица
  `product_items`: id (IDENTITY), name, `position`,
  `@ManyToOne(LAZY) Product`, FK `product_id`), добавленное поле
  `Product.items` (`@OneToMany(mappedBy = "product", cascade =
  CascadeType.ALL, orphanRemoval = true)`, `@Builder.Default`),
  `ProductItemDto` (record: id, name), `ProductItemsSyncResult`
  (record: created, updated, deleted, ignored), пустый
  `ProductItemRepository`. Существующие сущности не изменялись, кроме
  нового поля `Product.items`.
- Сценарии 1:1: 01 — добавление нового элемента (DTO без id,
  обратная ссылка обязательна); 02 — обновление существующего (DTO с
  своим id, строка не пересоздаётся — id сохраняется); 03 — удаление
  отсутствующего (orphanRemoval: ровно 1 DELETE, 0 INSERT, без
  `repository.deleteById`); 04 — полная синхронизация (create+
  update+delete одним вызовом, без дублей); 05 — пустая коллекция
  (удаление всех элементов данного Product, другие продукты не
  задеты); 06 — чужой/несуществующий id не применяется (ignored++,
  чужая запись не изменяется и не удаляется, FK цела); 07 —
  дублирующиеся имена новых элементов — IllegalArgumentException до
  commit (откат, частичных изменений нет); 08 — порядок: после
  каждой синхронизации `position` (0-based, без null) выставляется
  каждому оставшемуся элементу в порядке входного списка;
  09 — изменение коллекции DETACHED-продукта: DML не выполняется
  (отчёт [inMemorySize, dbCount] = [2, 1]), вторая фаза — тот же
  замысел через `synchronizeItems` на управляемом Product;
  10 — антипаттерн `setItems()`: commit падает с
  "no longer referenced" (all-delete-orphan не допускает REPLACEMENT),
  INSERT transient-элементов откатывается, 0 DELETE, состояние БД не
  изменилось.
- Фикстуры создаёт тест (не метод студента): товары
  `T36-<NN>-P#` с элементами; очистка `delete ... where name like
  'T36-%'` в @AfterEach. Тесты нетранзакционные (@SpringBootTest):
  сценарные транзакции — внутри методов студента, SQL — SqlCapture,
  состояние БД (FK, `position`) — native-SELECT (JdbcTemplate).
- Факты, подтверждённые экспериментально (Hibernate 6.4.4, Spring
  Boot 3.2, H2): замена коллекции через `setItems()` на маппинге
  `cascade = ALL + orphanRemoval` (= all-delete-orphan) — при
  flush/commit `HibernateException: A collection with
  cascade="all-delete-orphan" was no longer referenced by the owning
  entity instance` (Spring оборачивает в `JpaSystemException`);
  INSERTы transient-элементов, выполненные до падения, откатываются
  вместе с транзакцией; DELETE не выполняется; изменение коллекции
  detached-продукта вне сессии — DML не выполняется; изменение
  управляемой коллекции на месте (add/remove) — INSERT/UPDATE/
  orphan-DELETE по семантике; пустая входная коллекция — по одному
  DELETE на каждый элемент данного продукта.
- Красная линия: до реализации 10/10 красных (бина
  'productItemsSyncService' нет, сообщение «Задание не реализовано»);
  полный прогон после добавления темы 36: Tests run: 360, Failures:
  357, Errors: 3 = базовая линия (350 тестов, 347F/3E) + 10 новых
  красных; регрессий в других темах нет (новое поле `Product.items`
  на существующие тесты не влияет).
- Границы (PROJECT_SPEC.md, «Границы тем»): НЕ дублирует тему 06
  (базовый маппинг @OneToMany — здесь готовый фон), тему 24
  (поведение LAZY-коллекций: без замеров SQL инициализации и
  stale-сценариев; 24/TASK-10 — общий механический факт «detached-
  коллекция не сохраняется», 36/TASK-09 — тот же факт как ловушка
  сценария синхронизации + исправление через управляемый Product),
  тему 30 (merge/detached как жизненный цикл: здесь один конкретный
  сценарий с коллекцией, merge как инструмент не изучается), тему 31
  (сравнение orphanRemoval vs cascade = REMOVE: здесь orphanRemoval —
  рабочий инструмент сценария на Product/ProductItem), темы 25/26
  (батчинг: измеряется только присутствие DML и итоговое состояние
  БД, порядок/батчи DML — нет).
- Раскрытых решений нет: в TASK-файлах — только сигнатуры, TODO и
  описания механизмов; `answers/` не создавалась.

## Создание темы 37: Aggregate consistency: Order и OrderItems

### Текущая задача
Добавить тему 37: Aggregate consistency: Order и OrderItems.

### Статус темы 37
- [x] README.md
- [x] TASK-01.md … TASK-10.md
- [x] TASK01Test.java … TASK10Test.java
- [x] mvn test

### Следующий шаг
Реализация заданий студентом (красная линия: 370 тестов, 367
красных + 3 базовых ошибки тем 17/18).

### Детали
- Файлы: `tasks/37-aggregate-consistency/README.md` +
  `TASK-01.md`…`TASK-10.md`; тесты
  `src/test/java/com/example/jpalab/tasks/37-aggregate-consistency/`
  (пакет `com.example.jpalab.tasks.t37`), 10 тестовых классов.
- Артефакт студента (создаёт сам, минимальный starter в TASK-01):
  `com.example.jpalab.service.OrderAggregateService` (бин
  `orderAggregateService`, `@Service`), накопительный: 01 —
  `Long createOrder(List<OrderItemDto>)`; 02–04 —
  `addOrderItem`/`updateOrderItem`/`removeOrderItem`; 05–08 —
  `OrderItemsSyncResult synchronizeOrderItems(Long,
  List<OrderItemDto>)` + `void cancelOrder(Long)`; 09 — уточнение
  `createOrder` (валидация productId); 10 —
  `Object[] detachedOrderModification(Long, List<OrderItemDto>)`
  (демонстрация ловушки с отчётом).
- Стартовый код (main, без решений): enum `OrderStatus`
  (NEW/CONFIRMED/CANCELLED), сущность `OrderItem` (таблица
  `order_items`: id (IDENTITY), `@ManyToOne(LAZY) Product` (FK
  `product_id`, nullable=false), `int quantity`, `BigDecimal price`
  (19,2), `@ManyToOne Order` (FK `order_id`, nullable=false));
  изменённая сущность `Order`: `product` стал nullable (безопасно:
  темы 12/19 устанавливают product явно), добавлены поля
  `status` (`@Enumerated(STRING)`, `@Builder.Default` = NEW),
  `totalAmount` (BigDecimal 19,2, nullable), `items`
  (`@OneToMany(mappedBy = "order", cascade = ALL, orphanRemoval =
  true)`, `@Builder.Default`); DTO `OrderItemDto` (record: id,
  productId, quantity, price), `OrderItemsSyncResult` (record:
  created, updated, deleted, ignored); пустой
  `OrderItemRepository`.
- Сценарии 1:1: 01 — создание заказа с двумя элементами (cascade,
  статус NEW); 02 — добавление нового элемента (DTO без id,
  обратная ссылка, id первого элемента сохраняется); 03 —
  обновление существующего (DTO со своим id: id строки сохраняется,
  quantity/price обновляются, productId не применяется); 04 —
  удаление элемента (orphanRemoval, заказ жив); 05 — полная
  синхронизация (created=1, updated=1, deleted=1, ignored=0;
  строка A не пересоздана, C удалён); 06 — пересчёт totalAmount
  (30.00 = 3 × 10.00, dirty UPDATE строки orders); 07 —
  отрицательное quantity → IllegalArgumentException до commit (откат:
  «валидное» обновление A тоже не применяется); 08 — `cancelOrder`
  (1 UPDATE orders) + synchronizeOrderItems по CANCELLED-заказу →
  IllegalStateException (изменений нет); 09 — атомарность создания:
  несуществующий productId → IllegalArgumentException, дельта строк
  orders/order_items ноль (частичного сохранения нет); 10 —
  detached-заказ: clear + добавление transient-элемента вне сессии
  без merge — inMemorySize=1, dbCount=1, 0 DML (SqlCapture).
- Фикстуры создаёт тест: товары `T37-<NN>-P#`; очистка
  `delete from order_items` / `delete from orders` / `delete from
  products where name like 'T37-%'` в @AfterEach (orders/
  order_items — полная, прецедент темы 19). Тесты нетранзакционные
  (@SpringBootTest): сценарные транзакции — внутри методов
  студента, SQL — SqlCapture, состояние БД — native-SELECT
  (JdbcTemplate).
- Факты, подтверждённые экспериментально (Hibernate 6.4.4, Spring
  Boot 3.2, H2): persist управляемого Order с элементами в
  коллекции — 1 INSERT orders + N INSERT order_items (родитель
  раньше детей — IDENTITY), status = 'NEW', total_amount = NULL;
  изменение загруженной коллекции управляемого заказа на месте —
  обновлённая строка: 1 UPDATE (id сохраняется), новая: 1 INSERT,
  вынутая из коллекции: 1 DELETE (orphanRemoval), запись
  totalAmount — 1 UPDATE orders; IAE внутри транзакции — полный
  откат; несуществующий productId через прокси `getReference` —
  нарушение FK `order_items.product_id` на flush
  (`ConstraintViolationException`, Spring —
  `DataIntegrityViolationException`), ничего не коммитится;
  `setStatus(CANCELLED)` — 1 UPDATE orders, 0 UPDATE order_items;
  изменение коллекции DETACHED-заказа вне сессии — 0 DML, в памяти
  размер меняется, в БД изменений нет.
- Красная линия: до реализации 10/10 красных (бина
  'orderAggregateService' нет, сообщение «Задание не реализовано»);
  полный прогон после добавления темы 37: Tests run: 370,
  Failures: 367, Errors: 3 = базовая линия (360 тестов, 357F/3E) +
  10 новых красных; регрессий в других темах нет (изменения
  `Order` — nullable product + три новых поля — на существующие
  тесты не влияют).
- Границы (PROJECT_SPEC.md, «Границы тем»): НЕ дублирует тему 06
  (базовый маппинг @OneToMany — готовый фон), тему 24 (поведение
  LAZY-коллекций: без замеров SQL инициализации и stale-сценариев;
  24/TASK-10 — общий механический факт «detached-коллекция не
  сохраняется», 37/TASK-10 — тот же факт как ловушка агрегата
  Order, без «второй фазы»-исправления), тему 30 (merge/detached
  как жизненный цикл: здесь один конкретный сценарий с коллекцией,
  merge не изучается), тему 31 (сравнение orphanRemoval vs cascade
  = REMOVE: здесь orphanRemoval — рабочий инструмент сценария на
  Order/OrderItem), тему 36 (синхронизация из DTO: другой агрегат и
  другие DTO; у темы 36 синхронизация — единственный объект, здесь
  — полная карта входов изменения агрегата + totalAmount +
  CANCELLED + инвариант quantity + атомарность создания;
  антипаттерн setItems() не повторяется), тему 19 (транзакции:
  здесь атомарность — свойство агрегата,
  propagation/noRollbackFor/REQUIRES_NEW не используются).
- Раскрытых решений нет: в TASK-файлах — только сигнатуры, TODO и
  описания механизмов; `answers/` не создавалась.

## Создание темы 38: Soft delete и уникальные ограничения

### Текущая задача
Добавить тему 38: Soft delete и уникальные ограничения.

### Статус темы 38
- [x] README.md
- [x] TASK-01.md … TASK-10.md
- [x] TASK01Test.java … TASK10Test.java
- [x] mvn test

### Следующий шаг
Реализация заданий студентом (красная линия: 380 тестов, 377
красных + 3 базовых ошибки тем 17/18).

### Детали
- Файлы: `tasks/38-soft-delete-unique/README.md` +
  `TASK-01.md`…`TASK-10.md`; тесты
  `src/test/java/com/example/jpalab/tasks/38-soft-delete-unique/`
  (пакет `com.example.jpalab.tasks.t38`), 10 тестовых классов.
- Артефакт студента (создаёт сам, минимальный starter в TASK-01):
  `com.example.jpalab.service.SoftDeleteUniqueService` (бин
  `softDeleteUniqueService`, `@Service`), накопительный: 01 —
  `int softDeleteByEmail(String)`; 02 — `Map createAfterSoftDeleteReport(String, String)`;
  03 — `Map uniquenessScopeReport(String, String)`; 04 —
  `Map findActiveByEmailReport(String)`; 05 — `Map restoreByEmailReport(String)`;
  06 — `Map restoreReport(long, String)`; 07 — `Map softDeleteReleasingEmailReport(String, String)`;
  08 — `Map softDeleteReleasingUsernameReport(String, String)`; 09 —
  `Map uniqueFkReport(String, String, String)`; 10 —
  `Map emailTrapReport(String, String)`.
- Стартовый код (main, без решений): сущность `User` (таблица
  `users`: id (IDENTITY), `email` (UNIQUE, nullable — альтернативная
  стратегия опирается на то, что NULL не конфликтуют в
  UNIQUE-колонке), `username` (UNIQUE, NOT NULL — NULL-стратегия
  неприменима), `deleted` — БЕЗ `@SQLDelete`/`@Where`, soft delete —
  явный UPDATE флага сервисом студента); сущность
  `UserSubscription` (таблица `user_subscriptions`: id (IDENTITY),
  `@ManyToOne(LAZY) User` (FK `user_id`, UNIQUE — одна подписка на
  пользователя), `plan`); `UserRepository` (`findByEmail`/
  `findByUsername` — без фильтра по флагу: на сущности нет `@Where`,
  finder видит и удалённые строки); `UserSubscriptionRepository`
  (`findByUserId`).
- Сценарии 1:1: 01 — soft delete: UPDATE флага, строка остаётся в
  БД с deleted=true, DELETE FROM users = 0 (SqlCapture); 02 —
  новый User с тем же email после soft delete: created=false,
  violation=true, activeByEmail=0, deletedByEmail=1 (ловушка
  UNIQUE); 03 — обычный UNIQUE покрывает все физические строки:
  дубль блокируется и среди активных (activeDuplicateBlocked=true),
  и против удалённой строки (deletedDuplicateBlocked=true); 04 —
  поиск только активных: для удалённого activeId=null/
  activeCount=0/totalRowsByEmail=1, для активного — id найден;
  05 — restore: та же строка (id), deleted=false, email сохранён;
  06 — restore по id при занятом email: restored=true,
  emailRestored=false, emailConflict=true, email остаётся NULL,
  активный пользователь не затронут; 07 — soft delete с
  освобождением email (NULL): emailReleased=true, новая строка с
  тем же email, у старой email=null (deletedByEmail=0); 08 —
  username NOT NULL: tombstone-замена (oldUsernameChanged=true,
  не null и != оригиналу), оригинальный username занят новым
  пользователем; 09 — уникальный FK: старая подписка выживает
  (FK на логически удалённого родителя валиден), новый
  пользователь с тем же email — своя подписка, subscriptionsTotal=2;
  10 — ловушка + разрешение: occupiedByDeleted=true,
  newUserCreated=false, restored=true (тот же id),
  emailPreserved=true, активных с email — 1.
- Фикстуры создаёт тест: `T38-<NN>-…` (email/username/plan);
  очистка `delete from user_subscriptions` / `delete from users` в
  @AfterEach (полная). Тесты нетранзакционные (@SpringBootTest):
  сценарные транзакции — внутри методов студента +
  `TransactionTemplate` для фикстур, SQL (задание 01) — SqlCapture,
  состояние БД — native-SELECT (JdbcTemplate).
- Красная линия: до реализации 10/10 красных (бина
  'softDeleteUniqueService' нет, сообщение «Задание не реализовано»);
  полный прогон после добавления темы 38: Tests run: 380,
  Failures: 377, Errors: 3 = базовая линия (370 тестов, 367F/3E) +
  10 новых красных; регрессий в других темах нет (новые таблицы
  `users`/`user_subscriptions` и репозитории на существующие тесты
  не влияют).
- Границы (PROJECT_SPEC.md, «Границы тем»): НЕ дублирует тему 27
  (soft delete — механика аннотаций `@SQLDelete`/`@Where` не
  повторяется: на `User` их нет, soft delete здесь явный UPDATE;
  объект `Memo` не используется), тему 12 (у `User` нет Auditing и
  `@Version`), тему 39 (optimistic retry — конфликты UNIQUE здесь
  детерминированные, не гонки); уникальный FK — только на связке
  `User`/`UserSubscription`, общие каскады/связи — темы 05/06.
- Раскрытых решений нет: в TASK-файлах — только сигнатуры, TODO и
  описания механизмов; `answers/` не создавалась.

## Создание темы 39: Optimistic retry и идемпотентность

### Текущая задача
Добавить тему 39: Optimistic retry и идемпотентность.

### Статус темы 39
- [x] README.md
- [x] TASK-01.md … TASK-10.md
- [x] TASK01Test.java … TASK10Test.java
- [x] mvn test

### Следующий шаг
Реализация заданий студентом (красная линия: 390 тестов, 387
красных + 3 базовых ошибки тем 17/18).

### Детали
- Файлы: `tasks/39-optimistic-retry/README.md` +
  `TASK-01.md`…`TASK-10.md`; тесты
  `src/test/java/com/example/jpalab/tasks/39-optimistic-retry/`
  (пакет `com.example.jpalab.tasks.t39`), 10 тестовых классов.
- Артефакт студента (создаёт сам, минимальный starter в TASK-01):
  `com.example.jpalab.service.OptimisticRetryService` (бин
  `optimisticRetryService`, `@Service`), накопительный: 01 —
  `Map conflictReport(Long, BigDecimal, BigDecimal)`; 02 —
  `Map exceptionReport(Long)`; 03 —
  `Map reloadAndRetryReport(Long, int)`; 04 —
  `Map boundedRetryReport(Long, int, BigDecimal)`; 05 —
  `Map idempotentCreateReport(String, BigDecimal)`; 06 —
  `Map keyedOperationReport(String, Long, int)`; 07 —
  `Map racingKeysReport(String, Long, int)`; 08 —
  `Map multiProductConflictReport(Long, Long, BigDecimal, BigDecimal)`;
  09 — `Map collectionSyncConflictReport(Long, String, BigDecimal)`;
  10 — `Map sideEffectTrapReport(Long, Long, int)`.
- Стартовый код (main, без решений): сущность `IdempotencyRecord`
  (таблица `idempotency_records`: id (IDENTITY), `op_key` (UNIQUE,
  NOT NULL, length 64) — idempotency-ключ, `result` (length 255) —
  сериализованный результат операции для replay),
  `IdempotencyRecordRepository` (`findByKey`); сущность
  `OperationLog` (таблица `operation_logs`: id (IDENTITY),
  `product_id` — обычное `Long` без JPA-ассоциации и FK — запись
  журнала зафиксирована независимо и не откатывается вместе с
  основной транзакцией (в этом и есть ловушка наивного retry),
  `kind` (NOT NULL), `amount` (NOT NULL)), `OperationLogRepository`
  (`findByProductId`); конкурентные сценарии — на существующей
  сущности `Product` (с `@Version`, тема 12) и её коллекции `items`
  (`ProductItem`, тема 36) — новый маппинг не добавлялся.
- Сценарии 1:1: 01 — конфликт при одновременном обновлении
  Product: читатель забирает копию v0, победитель коммитит первым
  (цена, v0 -> v1), сохранение устаревшей копии проигравшим
  отклонено (loserCaught=true, finalPrice/finalVersion — победителя,
  loserPriceIgnored=true); 02 — тип конфликта на двух границах:
  repository.save — `ObjectOptimisticLockingFailureException`,
  em.merge — `OptimisticLockException` (причина у обоих —
  `StaleObjectStateException`), цену поднимают только победители
  (10.00 -> 12.00, version 0 -> 2); 03 — повторная загрузка и
  повторная попытка: `stock += delta` от устаревшей копии
  конфликтует, retry заново загружает и пере-применяет дельту к
  свежей копии (дельта учтена один раз, attempts=2,
  finalVersion=2); 04 — ограничение retry: «горячая» строка,
  конкурент быстрее каждой попытки, стоп ровно на maxAttempts
  (succeeded=false, exhausted=true, дельта не попала); 05 —
  идемпотентная операция по природе: «создай, если отсутствует» по
  имени — повтор не создаёт дубля (rowCountByName=1, тот же id);
  06 — повторный вызов с тем же idempotency-ключом: `stock -= delta`
  и `IdempotencyRecord` в одном commit'е, повтор с тем же ключом —
  replay сохранённого результата (списание одно, одна запись по
  ключу); 07 — retry для неидемпотентной операции: гонка двух
  «запросов» с одним ключом — проигравший конфликтует (simple-имя
  исключения в отчёте), перечитывает ключ -> replay, списание одно,
  запись одна; 08 — конфликт при обновлении нескольких Product:
  конфликт B откатывает и непострадавшее A (проверка по цене A
  сразу после отката), retry пере-применяет оба изменения
  (version A=1, B=2); 09 — конфликт при синхронизации коллекции:
  attempt «цена + новый ProductItem» откатывается целиком (INSERT
  элемента исчезает, 0 строк), retry заново добавляет элемент
  (1 строка, finalVersion=2); 10 — ловушка: побочный эффект
  (запись `OperationLog`) в собственном commit'е дублируется
  наивным retry (2 записи при одном списании), безопасный паттерн
  с idempotency-ключом — 1 запись; остатки в обеих фазах верные
  (100 - delta).
- Фикстуры создаёт тест: товары `T39-<NN>-widget` (08 —
  `T39-08-alpha`/`T39-08-beta`), ключи `T39-<NN>-KEY`; очистка
  `delete from operation_logs` / `delete from idempotency_records`
  / `delete from product_items` / `delete from products where name
  like 'T39-%'` в @AfterEach. Тесты нетранзакционные
  (@SpringBootTest): сценарные транзакции — внутри методов
  студента + `TransactionTemplate` (H2 READ COMMITTED), «гонки» —
  детерминированная однопоточная симуляция отдельными
  tx-транзакциями одного сервиса, состояние БД (цена/остаток/
  version/счётчики строк) — native-SELECT (JdbcTemplate).
- Красная линия: до реализации 10/10 красных (бина
  'optimisticRetryService' нет, сообщение «Задание не реализовано»);
  полный прогон после добавления темы 39: Tests run: 390,
  Failures: 387, Errors: 3 = базовая линия (380 тестов, 377F/3E) +
  10 новых красных; регрессий в других темах нет (новые таблицы
  `idempotency_records`/`operation_logs` на существующие тесты не
  влияют).
- Границы (PROJECT_SPEC.md, «Границы тем»): НЕ дублирует тему 12
  (`@Version` — базовая механика «версионный UPDATE, конфликт
  существует» там; здесь объект изучения — что делать ПОСЛЕ
  конфликта: reload + retry, лимит попыток, атомарность попытки;
  задания 01/02 — минимальный вход), без `@Lock` и без
  пессимистичной блокировки (тема 20 — блокировки строк здесь не
  используются), НЕ дублирует тему 38 (конфликты UNIQUE там —
  детерминированные ограничения на физические строки; UNIQUE
  `op_key` здесь — только инфраструктура idempotency-ключа, гонка
  разрешается версионным конфликтом + replay), тему 36
  (collection synchronization — маппинг `Product.items` только фон
  задания 09, объект изучения — атомарность версионного отката
  INSERT), идемпотентность без внешних систем (одна БД + таблица
  `idempotency_records`).
- Раскрытых решений нет: в TASK-файлах — только сигнатуры, TODO и
  описания механизмов; `answers/` не создавалась.

## Создание темы 40: Пессимистичная блокировка: reserve stock

### Текущая задача
Добавить тему 40: Пессимистичная блокировка: reserve stock.

### Статус темы 40
- [x] README.md
- [x] TASK-01.md … TASK-10.md
- [x] TASK01Test.java … TASK10Test.java
- [x] mvn test

### Следующий шаг
Реализация заданий студентом (красная линия: 400 тестов, 397
красных + 3 базовых ошибки тем 17/18).

### Детали
- Файлы: `tasks/40-reserve-stock/README.md` +
  `TASK-01.md`…`TASK-10.md`; тесты
  `src/test/java/com/example/jpalab/tasks/40-reserve-stock/`
  (пакет `com.example.jpalab.tasks.t40`), 10 тестовых классов.
- Артефакт студента (создаёт сам, минимальный starter в TASK-01):
  `com.example.jpalab.service.StockReserveService` (бин
  `stockReserveService`, `@Service`), накопительный: 01 —
  `Map reserveReport(Long, int)`; 02 —
  `Map overReserveReport(Long, int)`; 03 —
  `Map concurrentReserveReport(Long, int, int)`; 04 —
  `Map reserveWriteFormReport(Long, int)`; 05 —
  `Map readLockDecisionReport(Long, int)`; 06 —
  `Map timeoutReserveReport(Long, int)`; 07 —
  `Map rollbackReserveReport(Long, int)`; 08 —
  `Map multiReserveReport(List<Long>, int)`; 09 —
  `Map lastUnitRaceReport(Long, int)`; 10 —
  `Map lockWithoutTxReport(Long, int)`. Плюс два метода
  `ProductRepository` (сигнатуры в TASK-01/TASK-05):
  `findForReserve(Long)` (PESSIMISTIC_WRITE по id) и
  `findReserveRead(Long)` (PESSIMISTIC_READ по id).
- Стартовый код (main, без решений): нового маппинга/таблиц НЕТ —
  все сценарии на существующей сущности `Product`
  (`stockQuantity` с `@PositiveOrZero`, тема 12; `@Version` —
  фон, не объект изучения).
- Сценарии 1:1 (задания = 10 обязательных направлений темы):
  01 — простое резервирование: одна транзакция, check-then-act над
  строкой, прочитанной PESSIMISTIC_WRITE, отчёт reserved/stockAfter
  (10 -> 7 -> 3); 02 — попытка зарезервировать больше, чем есть:
  отказ — отчёт (reserved=false, rejected=true), остаток без
  изменений, операция после отказа жива; 03 — два конкурентных
  запроса на один товар: метод сам запускает два потока (свои
  транзакции), из 3+3 при остатке 5 ровно одна бронь успевает
  (successCount=1, failureCount=1, остаток 2); 04 —
  PESSIMISTIC_WRITE в момент резервирования: тест вооружает
  SqlCapture (тема 25) и требует в SQL транзакции брони
  `for update` (Hibernate дописывает режим в строку запроса —
  проверено экспериментально); 05 — PESSIMISTIC_READ в момент
  пред-резервной проверки: писатель держит не-закоммиченный UPDATE
  (5 -> 1, flush, 1500 мс), блокирующее чтение ждёт его коммита и
  решает «не хватает» на закоммиченном значении (stockAtLockedRead=1,
  sufficient=false, readElapsedMillis ~1500, decisionOnCommittedValue=true);
  06 — таймаут блокировки: держатель (сырой JDBC в тесте, 4 c) —
  одна блокирующая попытка обрывается ~2 c (timedOut=true,
  exceptionName=JpaSystemException на границе Spring, проверено
  экспериментально; вызов 1.2–3.6 c, в SQL есть `for update`),
  остаток не изменился, повтор через задание 01 после освобождения
  проходит (5 - 1 холдер - 2 бронь = 2); 07 — откат резерва при
  ошибке: в одной транзакции вычет + падающий шаг (RuntimeException) —
  откат возвращает остаток (10), новая бронь 1 единицы проходит
  (остаток 9); 08 — резерв нескольких товаров: по qty у каждого в
  одной транзакции, «всё или ничего»: у B (2 < 3) отказ — вычет у A
  откатился (10/2), при успехе по 1 — 9/1, stocksAfter — свежее
  чтение, insufficientId — id первого «не хватило» (null при успехе);
  09 — конкурентное резервирование последней единицы: 5 потоков на
  остаток 1 — ровно один победитель (winners=1, rejected=4, остаток
  0, перепродажи нет); 10 — капкан «лок без транзакции»: прямая
  блокирующая выборка без TransactionTemplate отклоняется стеком
  (lockAttemptFailed=true; exceptionName —
  InvalidDataAccessApiUsageException на границе Spring Data либо
  TransactionRequiredException при EntityManager.find — оба
  проверены экспериментально), остаток не изменился, правильная
  бронь в транзакции проходит (5 -> 3).
- Фикстуры создаёт тест: товары `T40-<NN>-widget` (08 —
  `T40-08-a`/`T40-08-b`); очистка `delete from products where name
  like 'T40-%'` в @AfterEach. Тесты нетранзакционные
  (@SpringBootTest): сценарные транзакции — внутри методов студента
  (+ `TransactionTemplate` в тестах для фикстур/держателя, H2 READ
  COMMITTED); конкурентные сценарии 03/09 — настоящие потоки внутри
  студенческих методов (агрегат детерминирован строковой
  блокировкой), 05/06 — детерминированные сценарии с лочами
  (писатель/держатель); состояние БД — native-SELECT (JdbcTemplate);
  форма SQL — SqlCapture (тема 25).
- Красная линия: до реализации 10/10 красных (бина
  'stockReserveService' нет, сообщение «Задание не реализовано»);
  полный прогон после добавления темы 40: Tests run: 400,
  Failures: 397, Errors: 3 = базовая линия (390 тестов,
  387F/3E) + 10 новых красных; регрессий в других темах нет
  (новый маппинг не добавлялся).
- Границы (PROJECT_SPEC.md, «Границы тем»): НЕ дублирует тему 20
  (там — механика: блокирующая выборка по имени, getLockMode,
  голый факт таймаута, дедлоки/порядок блокировок; здесь —
  прикладная операция reserve stock с отчётами: таймаут изучается
  как поведение операции (перехват + повтор после освобождения),
  дедлоков/порядка блокировок нет — мультирезерв блокирует в
  порядке аргументов без конкурентности), тему 12 (`@Version` у
  Product — только фон; оптимистичных конфликтов/retry в теме нет),
  тему 39 (optimistic retry — конфликты здесь исключены заранее
  строковой блокировкой, OptimisticLockingFailureException не
  возникает), тему 19 (rollback/propagation — откат в задании 07
  естественное следствие упавшего шага в одной транзакции).
  PESSIMISTIC_READ в задании 05 — прикладное решение
  пред-резервной проверки на закоммиченном значении (механика
  введена в теме 20/02).
- Раскрытых решений нет: в TASK-файлах — только сигнатуры, TODO и
  описания механизмов; `answers/` не создавалась.

## Создание темы 41: Идемпотентные операции БД

### Текущая задача
Добавить тему 41: Идемпотентные операции БД (повторный запрос,
upsert, deduplication, idempotency key, повторное создание записи,
безопасный retry, уникальные ограничения).

### Статус темы 41
- [x] README.md
- [x] TASK-01.md … TASK-10.md
- [x] TASK01Test.java … TASK10Test.java
- [x] mvn test

### Следующий шаг
Реализация заданий студентом (красная линия: 410 тестов, 407
красных + 3 базовых ошибки тем 17/18).

### Детали
- Идея темы: идемпотентность строится на idempotency key — UNIQUE-
  колонке на самой сущности (`Product.externalSku` для создания/
  обновления товара, `Order.clientOrderId` для создания заказа).
  Дедупликацию гарантирует строка БД с уникальным ключом;
  get-or-check в приложении — только «вернуть существующее без
  ошибки», UNIQUE-констрейнт — гарантия «даже если проверка
  проскочила в гонке, дубликата не будет».
- Задания (1 задание = 1 тест, difficulty 1→10, от простого к
  сложному):
  - 01 — повторное создание Product с тем же idempotency key
    (`createProductByKeyReport`: get-or-create; повтор — не update,
    строка одна, значения не меняются);
  - 02 — повторное создание Order с тем же idempotency key
    (`createOrderByKeyReport`: get-or-create заказа со статусом NEW,
    одним OrderItem и totalAmount = price × quantity; повтор не
    дублирует ни заказ, ни элементы);
  - 03 — upsert Product по внешнему ключу (`upsertProductReport`:
    create- или update-сторона; повтор — применение payload,
    строка одна; отличие от 01: там повтор — no-op);
  - 04 — уникальное ограничение на idempotency key
    (`uniqueKeyViolationReport`: прямой второй INSERT с тем же
    ключом БЕЗ get-or-check отклонён UNIQUE-ограничением —
    `DataIntegrityViolationException`; инвариант «одна строка на
    ключ» устоял);
  - 05 — повторный вызов после сбоя (`retryAfterFailureReport`:
    попытка 1 закоммичена, ответ «потерян» (исключение ПОСЛЕ
    коммита); retry с тем же ключом находит уже существующую
    строку — дубликата нет);
  - 06 — идемпотентное обновление (`idempotentUpdateReport`:
    set-семантика «price = value» сходится (3×20.00 = 20.00,
    setIdempotent=true) против delta-семантики «price = price +
    value» (10 + 3×20 = 70, deltaIdempotent=false));
  - 07 — идемпотентное удаление (`idempotentDeleteReport`: первое
    удаление стирало строку, повторное «не нашёл» — чистый результат
    без исключения, строк с ключом 0);
  - 08 — конкурентный upsert (`concurrentUpsertReport`: два
    потока в своих транзакциях, разные payload'ы, один ключ;
    UNIQUE пропускает ровно один INSERT, проигравший перехватывает
    `DataIntegrityViolationException` и добивает результат в новой
    tx; итог — 1 строка, согласованная пара из одного payload'а,
    2/2 потока с результатом);
  - 09 — идемпотентная синхронизация коллекции
    (`idempotentCollectionSyncReport`: неатомарная (коммит на
    элемент) синхронизация Product.items «падает» на последнем
    элементе первой попытки, оставляя частичное состояние; повторный
    прогон того же payload дедуплицирует по имени и доводит
    состояние до целевого — 3 элемента, 0 дублей);
  - 10 — ловушка: retry неидемпотентной операции
    (`retryNonIdempotentTrapReport`: накопительная дельта
    «stock −= 3» применена в попытке 1 (коммит), ответ «потерян»,
    наивный retry списывает ещё раз — 10 − 2×3 = 4 вместо
    10 − 3 = 7; idempotent=false).
- Артефакт студента: `com.example.jpalab.service.
  IdempotentOperationsService` (бин `idempotentOperationsService`,
  конструктор: ProductRepository + OrderRepository +
  PlatformTransactionManager; 10 накопительных методов, каждый
  возвращает `Map<String, Object>`-отчёт; стартовый код — в
  TASK-01.md). Решения не создавались.
- Стартовый код темы (в src/main, не решение): `Product.externalSku`
  и `Order.clientOrderId` (UNIQUE, nullable — NULL не конфликтуют,
  существующие строки не затрагиваются), derived-запросы
  `findByExternalSku`/`findByClientOrderId`.
- Факты стека (проверены экспериментально, scratch-тест удалён):
  - нарушение UNIQUE на границе `TransactionTemplate` —
    `org.springframework.dao.DataIntegrityViolationException`
    (cause — `org.hibernate.exception.ConstraintViolationException`);
  - конкурентный upsert: проигравший INSERT блокируется на
    уникальности до коммита победителя, затем отклонён —
    `DataIntegrityViolationException` на границе `tx.execute`
    проигравшего; повторное чтение в новой tx видит строку
    победителя. 10 прогонов: каждый раз ровно 1 строка на ключ и
    ровно один поток перехватывал нарушение; финальная пара —
    согласованный payload одного из двух (кто «победил» —
    недетерминировано, агрегат — детерминирован);
  - `JpaRepository.deleteById` для несуществующего id — no-op без
    исключения; идемпотентность удаления строится по КЛЮЧУ
    («не нашёл — результат, а не ошибка»).
- Тесты: `@SpringBootTest`, не-транзакционные (в теме нет
  `@Transactional`); сценарные tx — внутри студенческих методов +
  `TransactionTemplate` (H2 READ COMMITTED); задание 08 — настоящие
  два потока внутри студенческого метода (тест только читает
  агрегат); состояние БД — native-SELECT `JdbcTemplate` мимо
  L1-кэша; полная очистка фикстур T41-% (products/orders/
  order_items/product_items) в @AfterEach.
- mvn test: полный прогон после добавления темы 41: Tests run: 410,
  Failures: 407, Errors: 3 = базовая линия (400 тестов,
  397F/3E) + 10 новых красных (бина 'idempotentOperationsService'
  нет); 3 errors — та же базовая линия тем 17/18 (t17.TASK03Test,
  t17.TASK04Test, t18.TASK02Test); регрессий нет (новые колонки
  nullable UNIQUE — существующие сущности/тесты не затрагивают;
  проверено полным прогоном).
- Границы: НЕ дублирует тему 39 (optimistic retry — здесь нет
  оптимистичных конфликтов, reload-and-retry и retry-лимита;
  идемпотентность темы 39 строилась на таблице
  idempotency_records + replay результата, здесь — ключ на самой
  сущности: повторный запрос находит СТРОКУ; задание 10 —
  дублируется сама главная операция без ключа, а не побочный
  эффект OperationLog из 39/10), тему 12 (`@Version` — только
  фон, объектом изучения не является), тему 27 (soft delete —
  механики @SQLDelete/@Where нет; удаление в 07 — физическое,
  объект — поведение повторного удаления), тему 38 (soft delete и
  уникальность — там уникальные значения в конфликте с
  soft-deleted строками; здесь ограничение охраняет идемпотентность
  прямого создания, флагов удаления нет), тему 36 (синхронизация
  из DTO — diff-механика по id не повторяется; 09 — повторное
  применение частично применённой неатомарной синхронизации с
  дедупликацией по имени).
- Раскрытых решений нет: в TASK-файлах — только сигнатуры, TODO и
  описания механизмов; `answers/` не создавалась.
- Ссылки проверены: 10/10 команд TASK-файлов указывают на
  существующие классы и @Test-методы.

## Создание темы 42: Transactional outbox

### Текущая задача
Добавить тему 42: Transactional outbox (outbox, событие, транзакция,
гарантированная доставка, сохранение события в одной транзакции с
бизнес-данными, обработка outbox, повторная доставка, идемпотентность).

### Статус темы 42
- [x] README.md
- [x] TASK-01.md … TASK-10.md
- [x] TASK01Test.java … TASK10Test.java
- [x] mvn test

### Следующий шаг
Реализация заданий студентом (красная линия: 420 тестов, 417
красных + 3 базовых ошибки тем 17/18).

### Детали
- Идея темы: «двойной факт» (бизнес-операция + её событие) не может
  попасть в разные системы с гарантией «либо оба, либо ни одно» —
  «событие до данных» даёт сиротское событие (задание 10),
  «событие после данных» теряет событие при сбое между шагами.
  Transactional outbox: событие сохраняется в таблицу outbox
  (`OutboxEvent`) в ОДНОЙ транзакции с бизнес-данными; отдельный
  обработчик (poller) читает PENDING-строки и «доставляет» их;
  пометка PROCESSED вынимает строку из очереди; доставка —
  at-least-once, поэтому обработчик обязан быть идемпотентен.
  Брокеров (Kafka/RabbitMQ) в теме нет: «доставка» — обработка
  строки outbox-журнала, эффект фиксируется в существующем
  `OperationLog` (тема 39) — строка на событие, дубли заметны по
  счёту.
- Задания (1 задание = 1 тест, difficulty 1→10, от простого к
  сложному):
  - 01 — Order и событие в одной транзакции
    (`createOrderWithOutboxReport`: одна tx — Order (NEW,
    clientOrderId, элемент, total) + OutboxEvent (eventId =
    clientOrderId, ORDER_CREATED, aggregateId = id заказа, payload,
    PENDING); оба закоммичены нераздельно);
  - 02 — outbox-запись после успешного создания Order
    (`outboxRecordReport`: закоммиченная строка как будущий
    consumer-контракт: type/aggregateId/payload с id заказа/
    createdAt/PENDING);
  - 03 — отсутствие outbox-записи при rollback
    (`rollbackNoOutboxReport`: падающий шаг до коммита — откат
    уносит И заказ, И событие: ни того, ни другого);
  - 04 — повторная обработка outbox-записи
    (`reprocessOutboxReport`: вызов 1 — эффект + пометка в одной tx;
    вызов 2 — строка PROCESSED, пропускается: дубля эффекта нет);
  - 05 — идемпотентная обработка события
    (`idempotentConsumeReport`: доставка 1 — эффект закоммичен,
    пометка «потеряна» (строка снова PENDING); доставка 2 —
    idempotency-check в обработчике: эффект один, пометка дошла);
  - 06 — пометка события как обработанного
    (`markProcessedReport`: БД-локальный эффект и пометка
    AТОМАРНО в одной tx; строка уходит из PENDING, processed_at
    заполнен, журнал ссылается на aggregate_id);
  - 07 — обработка нескольких событий
    (`processMultipleReport`: producer — count заказов, каждый в
    своей tx; consumer — цикл «пока есть PENDING»; каждое событие
    доставлено ровно один раз: pendingLeft = 0, duplicates = 0);
  - 08 — ошибка обработки одного события
    (`failingEventHandlerReport`: на событие — своя tx; сбой на
    позиции failAt откатывает только его: строка осталась PENDING
    (без эффекта), остальные обработаны, обработчик не упал);
  - 09 — порядок обработки событий
    (`orderedProcessingReport`: poll-запрос ОБЯЗАН сортировать по
    id (FIFO = порядок создания) — готовый findByStatus без
    ORDER BY не подходит; подтверждение порядка — строчный id
    журнала, фиксирующий фактическую последовательность доставок);
  - 10 — ловушка: событие сохранено, бизнес-операция не выполнена
    (`orphanEventTrapReport`: tx#1 — событие (коммит); tx#2 — заказ
    (откат); сиротское событие о несуществующем заказе — зеркало
    задания 03, вся цена «отдельного» сохранения события).
- Артефакт студента: `com.example.jpalab.service.OutboxService`
  (бин `outboxService`, конструктор: OrderRepository +
  OutboxEventRepository + OperationLogRepository +
  PlatformTransactionManager; 10 накопительных методов, каждый
  возвращает `Map<String, Object>`-отчёт; стартовый код — в
  TASK-01.md). Решения не создавались.
- Стартовый код темы (в src/main, не решение): сущность
  `OutboxEvent` (таблица `outbox_events`: id, `event_id` UNIQUE
  NOT NULL length 64, `type` NOT NULL 64, `aggregate_id` Long NOT
  NULL без FK, `payload` 512, `status` NOT NULL 16, `created_at`,
  `processed_at`) и `OutboxEventRepository`
  (`findByEventId`/`findByStatus`).
- Факты стека (проверены экспериментально, scratch-тест удалён):
  - маппинг `OutboxEvent` работает: save/`findByEventId`/
    `findByStatus`, переход PENDING -> PROCESSED с `processedAt`;
  - откат `TransactionTemplate` (исключение до commit) убирает и
    бизнес-строки, и строки outbox, записанные в той же tx;
  - `OperationLog` принимает произвольные `product_id` (Long без
    FK) — в заданиях 04–06 агрегатом служит число 900001+;
  - у `OperationLog` нет UNIQUE — дубли доставки заметны только по
    счёту строк.
- Тесты: `@SpringBootTest`, не-транзакционные (в теме нет
  `@Transactional`); реальные границы транзакций — `TransactionTemplate`
  (в фикстурах тестов) и внутри методов студента (H2 READ
  COMMITTED); состояние БД — native-SELECT `JdbcTemplate` мимо
  L1-кэша; полная очистка фикстур T42-% (products/orders/
  order_items/outbox_events + журнал OUTBOX_ORDER_CREATED) в
  @AfterEach.
- mvn test: полный прогон после добавления темы 42: Tests run: 420,
  Failures: 417, Errors: 3 = базовая линия (410 тестов,
  407F/3E) + 10 новых красных (бина 'outboxService' нет); 3 errors
  — та же базовая линия тем 17/18 (t17.TASK03Test, t17.TASK04Test,
  t18.TASK02Test); регрессий нет (новая таблица outbox_events —
  существующие темы её не затрагивают).
- Границы: НЕ дублирует тему 09 (@Modifying — bulk-запросов нет:
  пометка — обычный save в tx), тему 19 (транзакции — откат в 03 и
  атомарность в 01/06 — прикладное следствие «событие в одной tx с
  бизнес-данными», механика propagation не изучается), тему 39
  (optimistic retry — нет @Version-конфликтов,
  OptimisticLockingFailureException и retry-лимита: «повторная
  доставка» — повтор обработки строки PENDING из журнала),
  Kafka/RabbitMQ в теме не используются; тема 41 (идемпотентные
  операции — get-or-create/upsert по ключу на сущности не
  повторяются: идемпотентность здесь на стороне ОБРАБОТЧИКА
  события, event_id — идентификатор события, а не ключ повторного
  запроса).
- Раскрытых решений нет: в TASK-файлах — только сигнатуры, TODO и
  описания механизмов; `answers/` не создавалась.
- Ссылки проверены: 10/10 команд TASK-файлов указывают на
  существующие классы и @Test-методы.

## Создание темы 44: Batch update и массовые операции

### Текущая задача
Добавить тему 44: Batch update и массовые операции (saveAll() на
партию Products, bulk update цен всей партии, bulk delete неактивных
Products, bulk update с условием, bulk delete с условием, частичный
сбой при массовой операции, очистка persistence context после bulk
update, bulk update и @Version, bulk update и Auditing, ловушка
«bulk update не обновляет managed entities»). Не дублировать
@Modifying темы 09, JDBC batching темы 26, bulk operations и PC темы
33.

### Статус темы 44
- [x] README.md
- [x] TASK-01.md … TASK-10.md
- [x] TASK01Test.java … TASK10Test.java
- [x] mvn test

### Следующий шаг
Реализация заданий студентом (красная линия: 440 тестов, 437
красных + 3 базовых ошибки тем 17/18).

### Детали
- Идея темы: batch-операция как ЕДИНИЦА работы над бизнес-набором
  строк (префикс `T44-<NN>`); bulk — инструмент batch: «одно
  SQL-выражение на N строк», число затронутых строк как результат,
  условия как ГРАНИЦА операции (02–05). Атомарность партии: валидные
  INSERTы до битой строки выполняются, но откат убирает их —
  частичного результата нет (06). Гигиена PC в batch-потоке: Ручной
  `em.clear()` после bulk (07) — в отличие от флага `clearAutomatically`
  темы 33; bulk слеп к `version` (08) и `updated_at` (09) на ЦЕЛОЙ
  партии; задание 10 — не бизнес-решение по stale-значениям (33/10),
  а второй bulk-шаг конвейера, чей WHERE перестал соответствовать БД
  после первого bulk (0 затронутых строк, без исключений).
- Артефакт студента: `ProductBatchRepository` (5 @Modifying-методов,
  контракт в README) + `ProductBatchService` (бин
  `productBatchService`, 10 накопительных методов, `TransactionTemplate`,
  `@PersistenceContext EntityManager em`); стартовый код обоих файлов —
  в TASK-01.md.
- Факты стека подтверждены экспериментально (scratch-запуск, затем
  удалён): 5 INSERT за saveAll (IDENTITY-немедленный, version 0,
  auditing заполнен); `saveAll` с битой строкой → 
  `jakarta.validation.ConstraintViolationException`, валидные INSERTы
  до битой выполняются и откатываются (0 строк в БД); JPQL bulk в
  Hibernate 6.4 принимает `p.price * :factor` и полные литералы enum;
  bulk не двигает `updated_at` и `version`; построчный save после bulk
  со свежей загрузкой — один guarded UPDATE (version 0 → 1, 
  `updated_at` только у этой строки); `em.clear()` + `em.find` — новая
  инстанция и новый SELECT; второй bulk по stale-цене — 0 строк.
- Красная линия: все 10 тестов красные — в контексте нет бина
  'productBatchService' (ожидаемое сообщение с указанием, что создать).
- Границы: @Modifying-механика (тема 09), JDBC-батчинг (тема 26),
  состояние PC после bulk и `clearAutomatically` (тема 33),
  одна-строка-ловушки 12/04 и 12/09 — закреплены в README.
- Раскрытых решений нет: в TASK-файлах — только сигнатуры, TODO и
  описания механизмов; `answers/` не создавалась.
- Ссылки проверены: 10/10 команд TASK-файлов указывают на
  существующие классы и @Test-методы.

## Создание темы 43: Optimistic locking для агрегата

### Текущая задача
Добавить тему 43: Optimistic locking для агрегата (@Version на
Order, @Version на OrderItem, конфликт внутри агрегата, версионные
номера строк, конфликт при добавлении/удалении items, изменение
totalAmount, атомарность, ловушка «версия обновляется только у
изменённой строки»). Не дублировать базовый @Version темы 12,
optimistic retry темы 39, пессимистичную блокировку темы 40.

### Статус темы 43
- [x] README.md
- [x] TASK-01.md … TASK-10.md
- [x] TASK01Test.java … TASK10Test.java
- [x] mvn test

### Следующий шаг
Реализация заданий студентом (красная линия: 430 тестов, 427
красных + 3 базовых ошибки тем 17/18).

### Детали
- Идея темы: `@Version` (тема 12 — механика на одиночной строке
  `Product`) применяется к агрегату из двух таблиц: у корня `Order`
  и у строк `OrderItem` СВОИ версионные колонки (стартовый код
  темы). Stale-UPDATE строки отклоняется
  (`ObjectOptimisticLockingFailureException` — подтип
  `org.springframework.dao.OptimisticLockingFailureException` на
  границе `TransactionTemplate.execute`), и ВЕСЬ транзакционный
  блок откатывается — частичных изменений агрегата нет (задания
  03–08). Ключевой нюанс: INSERT/DELETE строк `order_items` строку
  `orders` не обновляет, поэтому конфликт при
  добавлении/удалении/синхронизации (05, 06, 09) даёт UPDATE корня
  со stale-версией — пересчёт `totalAmount` (конвенция тем 36/37).
  Задание 10 — ловушка: версия обновляется только у изменённой
  строки, обновление ТОЛЬКО элемента не двигает версию корня и не
  делает снапшот корня устаревшим.
- Конкурентные сценарии (03–09, 10) — детерминированная симуляция
  без потоков: три транзакции `TransactionTemplate` (L — stale-
  снапшот через `findById` + инициализация LAZY-коллекции
  `order.getItems().size()`; W — свежая загрузка, изменение,
  COMMIT; C — save детэч-агрегата → merge → stale UPDATE →
  конфликт на коммите), тот же паттерн, что в теме 39. Проверенные
  факты: `getReferenceById` вне сессии → LazyInitializationException
  (снапшот только через `findById`); изменение LAZY-коллекции вне
  сессии тоже падает — инициализация внутри tx загрузки; исключение
  всплывает на границе `tx.execute` (коммит), а не внутри лямбды.
- Задания (1 задание = 1 тест, difficulty 1→10, от простого к
  сложному):
  - 01 — @Version на Order (`orderVersionReport`: обновление корня
    в одной tx — версия 0 → 1);
  - 02 — @Version на OrderItem (`itemVersionReport`: своя версия
    строки элемента 0 → 1, версия корня не меняется);
  - 03 — конфликт при одновременном обновлении Order
    (`orderUpdateConflictReport`: stale-UPDATE корня отклонён,
    выигравший статус остаётся, версия v0+1);
  - 04 — конфликт при одновременном обновлении OrderItem
    (`itemUpdateConflictReport`: то же для строки элемента, корень
    не затрагивается);
  - 05 — конфликт при добавлении OrderItem
    (`addItemConflictReport`: лоузер — элемент + пересчёт total на
    stale-снапшоте; INSERT откатывается, элемент не появляется);
  - 06 — конфликт при удалении OrderItem
    (`removeItemConflictReport`: orphanRemoval + пересчёт total;
    DELETE откатывается, элемент остаётся);
  - 07 — конфликт при изменении totalAmount
    (`totalAmountConflictReport`: выигравшая сумма остаётся);
  - 08 — атомарность при конфликте (`atomicityReport`: два эффекта
    лоузера — total + новый элемент — откатываются вместе);
  - 09 — конфликт при синхронизации коллекции
    (`concurrentSyncReport`: syncB на stale-снапшоте против
    закоммиченной syncA; весь diff syncB (создание + удаление = 2
    операции) откатывается, итог = результат syncA: 2 элемента,
    total 35.00);
  - 10 — ловушка «версия обновляется только у изменённой строки»
    (`versionScopeTrapReport`: обновление только элемента — корневая
    версия 0 → 0; последующее обновление корня закоммичивается без
    конфликта).
- Границы: НЕ дублирует тему 12 (@Version — известный инструмент,
  предмет — поведение на агрегате: конфликт, атомарность, область
  действия версии), тему 39 (optimistic retry — loser не
  ретраится: конфликт детектируется, фиксируется в отчёте и
  остаётся конфликтом; idempotency_records/replay не
  используются), тему 40 (пессимистичной блокировки нет вообще —
  только оптимистичная защита); механика diff/синхронизации тем
  36/37 в задании 09 — строительный блок, предмет — конфликт
  версии корня при синхронизации и полный откат diff.
- Красная линия: 10/10 тестов падают с Assertion «Задание не
  реализовано: в контексте нет бина 'orderVersionService'».
- mvn test: Tests run: 430, Failures: 427, Errors: 3, Skipped: 0 —
  базовая линия (420 тестов, 417F/3E) + 10 новых красных;
  3 errors — та же базовая линия тем 17/18 (t17.TASK03Test,
  t17.TASK04Test, t18.TASK02Test); регрессий нет (новые nullable
  версионные колонки существующие вставки/обновления не ломают —
  нативных INSERT в orders/order_items в тестах нет).
- Раскрытых решений нет: в TASK-файлах — только сигнатуры, TODO и
  описания механизмов; `answers/` не создавалась.
- Ссылки проверены: 10/10 команд TASK-файлов указывают на
  существующие классы и @Test-методы.

## Создание темы 45: Scenario debugging (находим и чиним баги)

### Текущая задача
Добавить тему 45: scenario debugging — 10 кейсов, где дефектный
стартовый код уже лежит в `src/main/java`, а тест заранее создан
(красный до исправления, зелёный после). Каждый кейс — типичный
production-сценарий из пройденных тем 01–36 (маппинг, dirty checking,
JPQL, пагинация, bulk, проекции). Difficulty 1–10 строго
возрастает. Решения в репо не раскрываются.

### Статус темы 45
- [x] README.md
- [x] CASE-01.md … CASE-10.md
- [x] CASE01Test.java … CASE10Test.java
- [x] дефектный стартовый код в `src/main/java`
- [x] mvn test (красная линия 10/10 подтверждена; зелёный после
      исправления каждого бага подтверждён отдельно и откатан)
- [x] CASE-11.md … CASE-20.md (вторая десятка, см. ниже)
- [x] CASE11Test.java … CASE20Test.java
- [x] дефектный стартовый код кейсов 11–20 в `src/main/java`
- [x] mvn test (красная линия 10/10 второй десятки подтверждена;
      зелёный 10/10 подтверждён и откатан; полный прогон 460 тестов
      без регрессий)
- [x] CASE-21.md … CASE-30.md (третья десятка, см. ниже)
- [x] CASE21Test.java … CASE30Test.java
- [x] дефектный стартовый код кейсов 21–30 в `src/main/java`
- [x] mvn test (красная линия 10/10 третьей десятки подтверждена;
      зелёный 10/10 подтверждён и откатан; полный прогон 470 тестов
      без регрессий)
- [x] CASE-31.md … CASE-40.md (четвёртая десятка, см. ниже)
- [x] CASE31Test.java … CASE40Test.java
- [x] дефектный стартовый код кейсов 31–40 в `src/main/java`
- [x] mvn test (красная линия 10/10 четвёртой десятки подтверждена;
      зелёный 10/10 подтверждён и откатан; полный прогон 480 тестов
      без регрессий)

### Следующий шаг
Студент находит и исправляет баги всех 30 кейсов (красная линия:
470 тестов, 458 красных + 12 ошибок = базовые 3 тем 17/18 + 3
runtime-ошибки кейсов 01/09/10 + 4 ошибки кейсов 11/14/16/18 +
2 ошибки кейсов 24/29).

### Детали
- Формат: в отличие от тем 01–44 (студент пишет код под TODO), здесь
  студент НАХОДИТ и исправляет заложенный баг; тест менять нельзя,
  чинится только `src/main/java`.
- Маппинг-кейсы 01–04, 06: сущности живут в `com.jpalabbugs.c01`…`c06`
  (вне основного скана, не влияют на темы 01–44); контекст кейса
  поднимает только свои сущности через
  `@DataJpaTest(excludeAutoConfiguration = JpaRepositoriesAutoConfiguration.class)`
  + `@EntityScan("com.jpalabbugs.cXX")` на своей H2-базе (в этом
  сборке Spring Boot 3.2.5 у @DataJpaTest нет атрибутов entities()/
  repositoryExcludeFilters()).
- Сервисные/запросные кейсы 05, 07–10: дефект в
  `com.example.jpalab.service`/`repository` (префикс `Scenario…`),
  работают на существующих `Product`/`Category`; фикстуры изолированы
  именами `T45-<NN>-…`, очистка в `@AfterEach`.
- Баги (дефектное состояние, стартовый код):
  01 `Feedback` без `@Id` (контекст не стартует);
  02 `Voucher` — `@SequenceGenerator(…, initialValue = 50)` (первый
     номер 50, а не 1);
  03 `Invoice.customer` — `@ManyToOne` без `@JoinColumn` (FK пишет в
     `customer_id`, а схема требует `customer_ref`);
  04 `Box.items` — `@OneToMany` без `mappedBy` (двойное владение:
     Hibernate добавляет джойн-таблицу `case04_box_items` и дублирует
     операции);
  05 `ScenarioPricingService.updatePrice` — без `@Transactional`
     (dirty checking не применяет смену цены);
  06 `Playlist.tracks` — `@OneToMany(mappedBy=…)` без cascade
     (`em.persist(playlist)` не сохраняет новые треки, id = null);
  07 `ScenarioCategoryReportRepository` — `p.category.name` в WHERE
     (неявный INNER JOIN отбрасывает осиротевшие товары до OR);
  08 `ScenarioCatalogService.pageByPrice` — `PageRequest` без Sort
     (страницы идут в естественном порядке БД);
  09 `ScenarioStockService.restockByPrefix` — `@Modifying` без
     транзакции (InvalidDataAccessApiUsageException);
  10 `ScenarioProductReportRepository` — проекция несёт LAZY-связь
     `p.category` (поля null, строки теряются, NPE в сервисе).
- Красная линия подтверждена экспериментально (scratch-запуски, затем
  удалены): 02 — первый id = 50 (allocationSize=50 без initialValue
  сдвига не даёт); 04 — в схеме появляется `case04_box_items`;
  06 — треки silent-loss, persist без исключения; 07 — size 3 вместо
  5; 10 — проекция отдаёт null-поля и 2 строки вместо 3.
- Зелёная линия подтверждена: каждый баг исправлен, 10/10 тестов
  зелёные, затем исходные дефектные файлы восстановлены из бэкапа.

### Кейсы 11–20 (вторая десятка, difficulty 1–10)

- Формат тот же: дефектный код в `src/main/java`, тест красный до
  исправления и зелёный после; тесты менять нельзя.
- Маппинг-кейсы 14, 15, 18: сущности в `com.jpalabbugs.c14`/`c15`/`c18`
  (тот же изолированный контекст, что у кейсов 01–04/06).
- Кейс 12: сущность + конфиг модуля в `com.jpalabbugs.c12`, контекст
  кейса — `@SpringBootTest(classes = IsolatedApp)` (автоконфигурация
  без основного класса, `@EnableAutoConfiguration` + `@EntityScan` +
  `@ComponentScan("com.jpalabbugs.c12")`), транзакции —
  `TransactionTemplate`.
- Сервисные/запросные кейсы 11, 13, 16–17, 19, 20: дефект в
  `com.example.jpalab.*` (префикс `Scenario…`), на существующих
  `Product`/`Category`; фикстуры `T45-<NN>-…`, очистка в `@AfterEach`.
- Баги (дефектное состояние):
  11 `ScenarioNativeReportRepository.findAboveStock` — native SQL с
     именем Java-поля `stockQuantity` (в H2 колонка `stock_quantity`;`
     запрос падает на уровне БД);
  12 `LedgerEntry` без `@EntityListeners(AuditingEntityListener.class)`
     и пустой `LedgerConfig` (нет `@EnableJpaAuditing`): `@Version`
     работает, а `updated_at` после UPDATE остаётся null;
  13 `ScenarioSpecFilterService.byCategory` — null-аргумент не
     означает «фильтр не применяется»: `cb.equal(join.get("name"),
     null)` + inner join дают пустой результат;
  14 `Promo.price` — `@Column` на POJO `Money` (без `@Embeddable`):
     контекст не стартует («Could not determine recommended JdbcType»);
  15 `Doc` — `@Inheritance(SINGLE_TABLE)` без `@DiscriminatorColumn`:
     Hibernate молча создаёт `DTYPE` со значениями-именами классов,
     а отчётная схема требует `doctype` со значениями `PDF`/`ODT`;
  16 `NoteTextConverter` — нет null-гварда: persist заметки без текста
     роняет поток NPE («Cannot invoke String.trim()»);
  17 `ScenarioFetchReportRepository` — derived-запрос + LAZY-категория:
     партия из 4 товаров собирается 1 + N prepared statements
     (тест требует ровно 1);
  18 `Ticket.labels` — `@ElementCollection` без `@CollectionTable`:
     Hibernate кладёт метки в `case18_ticket_labels`, а BI ждёт
     `case18_label_values` (BI-запрос не находит таблицу);
  19 `ScenarioPriceSyncService.syncPrices` — `@Transactional` без
     `rollbackFor`: checked `ScenarioSyncException` не откатывает
     транзакцию, допустимое изменение партии закоммичивается;
  20 `ScenarioReserveService.reserveStock` — логика «FOR UPDATE →
     sleep 150 мс → списать» вне транзакции: `@Lock(
     PESSIMISTIC_WRITE)` на derived-методе даёт
     InvalidDataAccessApiUsageException, оба потока не ждут друг
     друга (два «успешных» резерва вместо одного).
- Красная линия подтверждена (10/10; 6 failures + 4 errors):
  11 «Столбец STOCKQUANTITY не найден»; 12 `updated_at` = null;
  13 `filter(null, null)` = []; 14 контекст не стартует (JdbcType);
  15 колонки `[PAGES, ID, DTYPE, TITLE]`, нет `DOCTYPE`;
  16 NPE в конвертере; 17 «expected: 1L but was: 3L» (1 + N);
  18 «Таблица CASE18_LABEL_VALUES не найдена»;
  19 цена 50.00 закоммичена (ожидался откат к 100.00);
  20 оба потока упали с «Query requires transaction be in progress».
- Зелёная линия подтверждена: все 10 багов исправлены, 10/10 тестов
  зелёные (включая CASE12Test по отдельности — свежий JVM), затем
  исходные дефектные файлы восстановлены из бэкапа.
- Детерминированность CASE12: `AuditingEntityListener` получает
  `AuditingHandler` через СТАТИЧЕСКИЙ автовайр-кэш
  `SpringBeanAutowiringSupport` — если в том же JVM раньше поднимался
  контекст с `@EnableJpaAuditing` (основное приложение), auditing
  «проявляется» и в изолированном контексте кейса. Поэтому дефект
  сделан в сущности (нет слушателя) — красный держится и в пакетном
  прогоне, и в одиночном; исправление включает оба звена
  (слушатель на сущности + `@EnableJpaAuditing` в `LedgerConfig`).
- Ошибки имён derived-запросов (проверено на этом стеке):
  `findByNameLocked`/`findBatchByNamePrefix` разбираются Spring Data
  3.2.5 как путь свойства (name.locked) и роняют контекст на старте —
  в кейсах 17/20 используются только канонические имена
  (`findByNameStartingWith`, `findByName`).
- Стек-факты кейсов 11–20 дописаны в
  `tasks/45-scenario-debugging/README.md`.
- Раскрытых решений нет: в CASE-файлах 11–20 — только сценарий,
  стартовый (дефектный) код, команда проверки и критерий приёмки;
  `answers/` не создавалась.
- Ссылки проверены: 10/10 команд CASE-11…20 указывают на
  существующие классы и @Test-методы.

### Кейсы 21–30 (третья десятка, difficulty 1–10)

- Формат тот же: дефектный код в `src/main/java`, тест красный до
  исправления и зелёный после; тесты менять нельзя.
- Кейс 27 (маппинг): сущность `com.jpalabbugs.c27.Case27Document`
  (тот же изолированный контекст, что у кейсов 01–04/06/14/15/18).
- Кейсы 21/22: собственные инфраструктурные сущности `Case21AuditLog`
  (таблица `case21_audit_log`) и `Case22Wallet` (таблица
  `case22_wallet`) + репозитории; кейсы 23–26, 28–30 — на
  существующих `Product`/`Category`/`Order`/`StockMove` без изменения
  маппинга; фикстуры `T45-<NN>-…`, очистка в `@AfterEach`.
- Баги (дефектное состояние):
  21 `ScenarioAuditService.adjustStockAndAudit` — `writeAudit` с
     `REQUIRES_NEW` вызывается напрямую внутри класса (self-invocation
     без прокси): отдельная транзакция не возникает, строка аудита
     откатывается вместе с основной операцией (count = 0);
  22 `ScenarioWalletTransferService.transfer` — без `@Transactional`:
     списание закоммичено собственной (авто-)транзакцией, контроль
     «overdraft» после него отклоняет перевод — суммарный баланс
     100.00 уходит в -50.00;
  23 `ScenarioCategoryReportService.categoryProductCounts` — ленивая
     коллекция `category.getProducts().size()` на каждую категорию:
     1 + 3 SELECT-ов по `products` вместо одного запроса;
  24 `ScenarioOrderItemsService.orderItemQuantities` — заказ загружен
     мгновенно завершающимся вызовом репозитория, LAZY-коллекция
     `Order.items` вычитывается вне сессии: LazyInitializationException
     «could not initialize proxy - no Session» (ошибка);
  25 `ScenarioStockCountService.countMovesForSymbol` —
     `FlushModeType.COMMIT` + нет явного flush до native-SELECT:
     подсчёт считает 2 вместо 3 (новый INSERT ещё не записан);
  26 `ScenarioStockLoadService.loadStockMoves` — явный `em.flush()` в
     цикле после каждой записи: 30 SEQUENCE-INSERT-ов = 30 SQL-
     выражений вместо 1 (батч не набирается); контекст кейса даёт
     `hibernate.jdbc.batch_size=10`;
  27 `Case27Document` — нет `@Where`: JPQL возвращает «удалённые»
     документы вместе с активными (обе строки физически в таблице);
  28 `ScenarioProductUpdateService.updateStock` — сущность загружена
     `findById` в чужой транзакции (detached), метода не обёрнут в
     транзакцию: изменение молча теряется (в БД 10 вместо 42);
  29 `ScenarioProductLookupService.findProductOrNull` —
     `em.getReference` возвращает LAZY-прокси даже для
     несуществующего id (никогда не null); при срабатывании
     `isNull()` AssertJ вызывает `toString()` прокси вне сессии —
     LazyInitializationException (ошибка);
  30 `ScenarioProductMergeService.applyStockUpdates` — результат
     `em.merge(detached)` пропущен, правки продолжаются на исходном
     detached-объекте: в БД промежуточное 77 вместо итогового 88.
- Красная линия подтверждена (10/10; 8 failures + 2 errors):
  21 auditCount 0 вместо 1; 22 суммарный баланс -50.00 вместо 100.00;
  23 «expected: 0L but was: 3L» (N+1 по `products`);
  24 LazyInitializationException (Order.items, no Session);
  25 «expected: 3L but was: 2L»;
  26 «expected: 1L but was: 30L» (flush в цикле);
  27 JPQL вернул [ACTIVE, DELETED] вместо [ACTIVE];
  28 остаток 10 вместо 42;
  29 LazyInitializationException (прокси Product#999999999, no
  Session);
  30 остаток 77 вместо 88.
- Зелёная линия подтверждена: все 10 багов исправлены, 10/10 тестов
  зелёные, затем исходные дефектные файлы восстановлены из бэкапа;
  полный прогон 470 тестов без регрессий.
- Стек-факты кейсов 21–30 дописаны в
  `tasks/45-scenario-debugging/README.md` (включая: 30 SEQUENCE-
  INSERT-ов с `batch_size=10` без flush в цикле = ОДНО SQL-выражение
  по `SqlCapture` — prepared statement создаётся один раз на
  батч-окно сущности; это же зафиксировано в фактах темы 26).
- Раскрытых решений нет: в CASE-файлах 21–30 — только сценарий,
  стартовый (дефектный) код, команда проверки и критерий приёмки;
  `answers/` не создавалась.
- Ссылки проверены: 10/10 команд CASE-21…30 указывают на
  существующие классы и @Test-методы.

## Создание темы 45: кейсы 31–40 (четвёртая десятка)

### Текущая задача
Дописать тему 45 до 40 кейсов: обязательная четвёртая десятка
31–40 (orphanRemoval vs cascade remove; self-invocation
@Transactional; bulk update и persistence context; custom repository
без EntityManager; keyset pagination без tie-breaker; collection
synchronization без проверки принадлежности; согласованность
агрегата без атомарности; soft delete и уникальный email;
optimistic retry с дублированием эффекта; reserve stock без
блокировки). Формат прежний: один кейс = один тест, красный до
исправления и зелёный после, решения не раскрывать.

### Статус
- [x] CASE-31.md … CASE-40.md
- [x] CASE31Test.java … CASE40Test.java (пакет
      `com.example.jpalab.tasks.t45`, 1 кейс = 1 @Test)
- [x] дефектный стартовый код кейсов 31–40 в `src/main/java`
- [x] mvn test: красная линия 10/10 (6F + 4E), зелёный 10/10
      подтверждён и откатан; полный прогон 480 тестов: 464F + 16E
      = базовые 3 (темы 17/18) + 458F/12E (кейсы 01–30) + 6F/4E
      (кейсы 31–40), без регрессий
- [x] README темы 45 обновлён (таблицы 31–40, правила 40/40,
      стек-факты 31–40)
- [x] ссылки проверены: команды CASE-31…40 указывают на
      существующие классы и @Test-методы

### Следующий шаг
Студент находит и исправляет баги всех 40 кейсов (красная линия:
480 тестов, 464 красных + 16 ошибок).

### Детали
- Файлы: `tasks/45-scenario-debugging/CASE-31.md` … `CASE-40.md`;
  тесты `src/test/java/com/example/jpalab/tasks/45-scenario-debugging/`
  (пакет `com.example.jpalab.tasks.t45`).
- Дефектный стартовый код (все — `src/main/java`):
  - 31: пакет `com/jpalabbugs/c31/` (`Report31`, `Section31`) —
    `cascade = REMOVE` без orphanRemoval;
  - 32: `service/ScenarioStockAdjustService.java` —
    self-invocation @Transactional-метода (TransactionRequiredException);
  - 33: `service/ScenarioBulkPromoService.java` — bulk UPDATE, затем
    save перезаписывает bulk-изменение (119.90 вместо 129.90);
  - 34: `repository/ScenarioStockValueRepositoryCustomImpl.java`
    (+ `ScenarioStockValueRepositoryCustom`, база
    `ScenarioStockValueRepository`) — поле EntityManager без
    `@PersistenceContext` (NPE);
  - 35: `service/ScenarioKeysetCatalogService.java` — keyset без
    tie-breaker на неединственном поле (8 вместо 11, 2 строки
    потеряны);
  - 36: `service/ScenarioProductItemsSyncService.java` — перепись
    элементов без проверки принадлежности (999 на чужом продукте);
  - 37: `service/ScenarioOrderTotalService.java` — createOrder без
    @Transactional (заказ=1, строк=0, остаток=10);
  - 38: `service/ScenarioAccountService.java` — soft delete не
    освобождает уникальный email (DataIntegrityViolationException);
  - 39: `service/ScenarioDiscountService.java` — retry повторяет
    применение скидки (81.00 вместо 90.00); сущность
    `entity/IdempotencyRecord.java` + `repository/IdempotencyRecordRepository.java`;
  - 40: `service/ScenarioStockReservationService.java` +
    `repository/ScenarioStockReservationRepository.java` — параллельный
    find→проверка→save без блокировки (остаток -3 вместо 0).
- Существующий `entity/Case32StockItem.java` дополнен конструктором
  `(String, int)`, который использует CASE32Test (без него тесты
  темы не компилировались).
- Падения до исправления (подтверждено прогоном): CASE31 —
  sectionsInDb = 2 вместо 1; CASE32 — TransactionRequiredException;
  CASE33 — price = 119.90 вместо 129.90; CASE34 — NPE (EntityManager
  null); CASE35 — total = 8 вместо 11; CASE36 — цена 999.00 на
  чужом продукте; CASE37 — orderCount = 1, lineCount = 0; CASE38 —
  DataIntegrityViolationException; CASE39 — total = 81.00 вместо
  90.00; CASE40 — ObjectOptimisticLockingFailureException (побочный
  эффект: остаток -3).
- Стек-факт (кейс 31): на этом стеке orphan-удаление ребёнка,
  вынутого из коллекции управляемого родителя, выполняется только
  при `orphanRemoval = true` + каскаде PERSIST/MERGE;
  `cascade = REMOVE` (с или без orphanRemoval) orphan-DELETE не
  даёт. Поэтому ожидаемая форма исправления кейса 31 — маппинг в
  стиле темы 31 (PERSIST/MERGE + orphanRemoval).
- Ссылки проверены: 10/10 команд CASE-31…40 указывают на
  существующие классы и @Test-методы.
- Раскрытых решений нет: в CASE-файлах 31–40 — только сценарий,
  стартовый (дефектный) код, команда проверки и критерий приёмки;
  `answers/` не создавалась.

## Создание темы 45: кейсы 41–50 (пятая десятка)

### Текущая задача
Дописать тему 45 до 50 кейсов: обязательная пятая десятка 41–50
(идемпотентная операция с повторным вызовом; transactional outbox
без транзакции; optimistic locking агрегата без @Version; batch
update с частичным сбоем; пагинация с фильтром и неустойчивым
порядком; read model с LAZY-полем; auditing без @EnableJpaAuditing;
целостность данных без ограничения; индекс без фильтра;
синхронизация коллекции с дубликатами). Формат прежний: один кейс =
один тест, красный до исправления и зелёный после, решения не
раскрывать.

### Статус
- [x] CASE-41.md … CASE-50.md
- [x] CASE41Test.java … CASE50Test.java (пакет
      `com.example.jpalab.tasks.t45`, 1 кейс = 1 @Test)
- [x] дефектный стартовый код кейсов 41–50 в `src/main/java`
- [x] mvn test: красная линия 10/10 (7F + 3E), зелёный 10/10
      подтверждён и откатан; полный прогон 490 тестов: 471F + 19E
      = базовые 3 (темы 17/18) + 464F/13E (кейсы 01–40) + 7F/3E
      (кейсы 41–50), без регрессий
- [x] README темы 45 обновлён (таблицы 41–50, правила 50/50,
      стек-факты 41–50)
- [x] ссылки проверены: команды CASE-41…50 указывают на
      существующие классы и @Test-методы

### Следующий шаг
Тема 45 завершена (50 кейсов). Студент находит и исправляет баги
(красная линия: 490 тестов, 471 красных + 19 ошибок).

### Детали
- Файлы: `tasks/45-scenario-debugging/CASE-41.md` … `CASE-50.md`;
  тесты `src/test/java/com/example/jpalab/tasks/45-scenario-debugging/`
  (пакет `com.example.jpalab.tasks.t45`).
- Дефектный стартовый код (все — `src/main/java`):
  - 41: `service/ScenarioIdempotentCatalogService.java` —
    upsert всегда создаёт новую строку (повторный вызов роняет
    нарушение UNIQUE `products.external_sku`);
  - 42: `service/ScenarioOutboxEventWriter.java` —
    `@Transactional(propagation = REQUIRES_NEW)`: событие
    закоммичено, а заказ откатился («сиротское» событие);
  - 43: `entity/Case43Invoice.java` + `entity/Case43InvoiceLine.java`
    (+ `repository/Case43InvoiceRepository.java`) — у агрегата нет
    @Version: устаревший merge молча затирает чужое изменение
    строки (lost update);
  - 44: `service/ScenarioProductBatchUpdateService.java` —
    try/catch в цикле проглатывает сбой строки: пакет частично
    применяется и закоммичивается;
  - 45: `service/ScenarioPriceReportService.java` — «дедупликация»
    экспорта по ключу сортировки (цене) через LinkedHashMap:
    выбрасывает товары, делящие цену (3 вместо 5);
  - 46: `service/ScenarioCatalogReadModelService.java` — LAZY-поле
    `category` читается после завершения транзакции загрузки
    (LazyInitializationException);
  - 47: пакет `com/jpalabbugs/c47/` (`Case47AuditEntry` —
    @EntityListeners + @Version + @LastModifiedDate; `Case47Config`
    — без @EnableJpaAuditing): `updated_at` остаётся пустым;
  - 48: `entity/Case48Account.java` — у `account_number` нет
    unique: прямой SQL вставляет дубликат мимо сервиса;
  - 49: `entity/Case49SlotClaim.java` (+ `service/
    ScenarioSlotClaimService.java`) — UNIQUE-индекс по `claim_key`
    без фильтра: неактивная (историческая) строка блокирует новую
    фиксацию;
  - 50: `service/ScenarioCourseEnrollmentService.java` (+
    `entity/Case50Student.java`, `entity/Case50Course.java`,
    `repository/Case50StudentRepository.java`,
    `repository/Case50CourseRepository.java`) — дубликат id во
    входном списке даёт вторую ссылку на студента (дубль в
    `case50_course_students`).
- Падения до исправления (подтверждено прогоном): CASE41 —
  ConstraintViolationException на повторном INSERT; CASE42 — в
  `outbox_events` событие с event_id (count 1 вместо 0); CASE43 —
  «Expecting code to raise a throwable» (merge без версии не
  бросает, amount затёрт 100.00 вместо 200.00); CASE44 — цены
  применены (11.11 вместо 10.00) и исключения нет; CASE45 —
  hasSize(3) вместо 5 (товары с ценой 15.00 выкинуты); CASE46 —
  LazyInitializationException (Category#50, no Session); CASE47 —
  `updated_at` null (и AuditingHandler в модульном контексте нет);
  CASE48 — прямой INSERT дубликата прошёл (rejected=false);
  CASE49 — DataIntegrityViolationException на повторной фиксации;
  CASE50 — DataIntegrityViolationException при flush (две строки
  на студента в join-таблице).
- Стек-факты (проверено, записаны в README темы 45):
  - кейс 43: версии нужны на строках, которые реально обновляют;
    merge устаревшей копии несёт в UPDATE только состояние
    ИНИЦИАЛИЗИРОВАННЫХ коллекций — неинициализированная LAZY-
    коллекция строки не затрагивает;
  - кейс 47: (1) @LastModifiedDate заполняется только при реальном
    UPDATE — без @Version UPDATE не исполняется; (2) spring-aspects
    регистрирует ГЛОБАЛЬНЫЙ AspectJ-аспект AnnotationBeanConfigurerAspect:
    если раньше в JVM стартовал контекст с @EnableJpaAuditing, он
    проинжектит AuditingHandler во ВСЕ инстансы AuditingEntityListener
    — чужой auditing «проявляется» в изолированном модуле;
    детерминированность кейса в обоих порядках запуска (свежий JVM /
    основной контекст раньше) обеспечена проверкой собственного
    AuditingHandler именно в модульном контексте;
  - кейс 49: UNIQUE-индекс H2 не знает про `active`; при
    освобождении ключа (claim_key = NULL) внутри одной транзакции
    INSERT новой строки исполняется ДО UPDATE старой — без
    saveAndFlush нарушение уникальности.
- Зелёная линия подтверждена для всех 10 кейсов (10/10) и дефектные
  файлы восстановлены; кейс 47 проверен отдельно в обоих порядках
  (свежий JVM: красный→зелёный после фикса; основной контекст
  раньше: красный→зелёный после фикса).
- Ссылки проверены: 10/10 команд CASE-41…50 указывают на
  существующие классы и @Test-методы.
- Раскрытых решений нет: в CASE-файлах 41–50 — только сценарий,
  стартовый (дефектный) код, команда проверки и критерий приёмки;
  `answers/` не создавалась.
