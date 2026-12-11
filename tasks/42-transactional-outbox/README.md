# Тема 42. Transactional outbox

Задачи по теме 42 — «transactional outbox: outbox, событие,
транзакция, гарантированная доставка, сохранение события в одной
транзакции с бизнес-данными, обработка outbox, повторная доставка,
идемпотентность».

## Суть темы

Классическая проблема «двух записей»: бизнес-операция (создал заказ)
и её уведомление/событие (оплате, поиску, индексу) не могут попасть
в разные системы с гарантией «либо оба, либо ни одно»:

- если отправить событие ДО сохранения данных — данные не сохранились,
  а событие уже ушло (событие о том, чего не случилось — задание 10);
- если отправить событие ПОСЛЕ сохранения — между двумя шагами может
  случиться сбой: данные сохранены, а событие потеряно (никогда не
  будет доставлено).

**Transactional outbox** решает это тем, что событие сохраняется в
базу данных, в ОДНОЙ транзакции с бизнес-данными — в таблицу outbox
(`OutboxEvent`, стартовая инфраструктура темы). Дальше отдельный
обработчик (poller/consumer) периодически читает строки из outbox и
«доставляет» их (выполняет эффект). Гарантированная доставка строится
на двух фактах:

- событие и бизнес-данные коммитятся вместе или откатываются вместе —
  события о несуществующих данных быть не может (задания 01–03);
- строка outbox живёт в БД, пока не будет обработана: обработчик
  может падать, перезапускаться и обрабатывать одну и ту же строку
  сколько угодно раз — обработчик должен быть идемпотентен, а пометка
  «обработано» двигает строку из PENDING в PROCESSED (задания
  04–09).

В теме нет брокера (Kafka/RabbitMQ): «доставка» — это обработка
строки outbox-журнала внутри приложения; эффект доставки фиксируется
в существующем журнале побочных эффектов `OperationLog` (тема 39:
`product_id` + `kind` + `amount`, уникальности нет — дубли заметны
по счёту строк).

Над этой инфраструктурой вы строите в одном сервисе
`OutboxService` (бин `outboxService`) десять операций: создание
Order и события в одной транзакции (задание 01), запись outbox после
успешного создания Order (задание 02), отсутствие outbox-записи при
rollback (задание 03), повторная обработка outbox-записи (задание
04), идемпотентная обработка события (задание 05), пометка события
как обработанного (задание 06), обработка нескольких событий
(задание 07), ошибка обработки одного события (задание 08), порядок
обработки событий (задание 09) и ловушка «событие сохранено, но
бизнес-операция не выполнена» (задание 10).

## Артефакт студента

`com.example.jpalab.service.OutboxService` — `@Service("outboxService")`,
конструктор: `OrderRepository`, `OutboxEventRepository`,
`OperationLogRepository`, `PlatformTransactionManager` (из него —
`TransactionTemplate`). Десять накопительных методов (каждый
возвращает `Map<String, Object>`-отчёт; стартовый код — в TASK-01.md):

1. `createOrderWithOutboxReport(String clientOrderId, Long productId, int quantity, String price)`;
2. `outboxRecordReport(String clientOrderId, Long productId, int quantity, String price)`;
3. `rollbackNoOutboxReport(String clientOrderId, Long productId, int quantity, String price)`;
4. `reprocessOutboxReport(Long outboxId)`;
5. `idempotentConsumeReport(Long outboxId)`;
6. `markProcessedReport(Long outboxId)`;
7. `processMultipleReport(String keyPrefix, Long productId, int count)`;
8. `failingEventHandlerReport(String keyPrefix, Long productId, int count, int failAt)`;
9. `orderedProcessingReport(String keyPrefix, Long productId, int count)`;
10. `orphanEventTrapReport(String clientOrderId, Long productId, int quantity, String price)`.

## Стартовый код темы (в src/main, не решения)

- Сущность `OutboxEvent` (таблица `outbox_events`):
  `id` (IDENTITY), `event_id` (UNIQUE NOT NULL, length 64 —
  идентификатор события, дедупликация/поиск), `type` (NOT NULL, 64 —
  тип события, в теме всегда `ORDER_CREATED`), `aggregate_id`
  (Long NOT NULL — обычный `Long` без JPA-ассоциации/FK, как
  `OperationLog.productId` темы 39), `payload` (512 — данные
  события; формат задания 02:
  `{"orderId":<id>,"total":"<total>"}`), `status` (NOT NULL, 16 —
  `PENDING`/`PROCESSED`), `created_at` (LocalDateTime),
  `processed_at` (LocalDateTime).
- `OutboxEventRepository`: `findByEventId(String)`,
  `findByStatus(String)` — БЕЗ ORDER BY: упорядоченный poll-запрос
  (задание 09) студент пишет сам.
- Существующая инфраструктура, которую использует тема (создана в
  других темах): `Order`/`OrderItem`/`OrderRepository` (агрегат;
  `client_order_id` — тема 41), `OperationLog`/
  `OperationLogRepository` (журнал эффектов, тема 39).

## Границы темы (что НЕ повторяем)

- **Тема 09** — `@Modifying`: bulk-UPDATE/DELETE-запросы здесь не
  используются; пометка события — обычный `save` сущности в
  транзакции (объект изучения — атомарность «эффект + пометка», а не
  JPQL-модификатор).
- **Тема 19** — транзакции: механика rollback/propagation не
  повторяется; откат в задании 03 и атомарность в 01 — прикладное
  следствие «событие живёт в одной транзакции с бизнес-данными».
- **Тема 39** — optimistic retry: здесь нет `@Version`-конфликтов,
  нет `OptimisticLockingFailureException`, нет reload-and-retry и
  retry-лимита. «Повторная доставка» (задания 04–05) — это повторная
  обработка строки PENDING из outbox-журнала (ат-лист-онс +
  идемпотентный обработчик), а не повтор версионно конфликтующего
  UPDATE.
- **Брокеры сообщений** (Kafka/RabbitMQ) в теме не используются:
  outbox-журнал и его обработчик — в приложении, эффект доставки —
  строки `OperationLog`.
- **Тема 41** — идемпотентные операции: get-or-create/upsert по
  ключу на сущности не повторяются; здесь идемпотентность — на стороне
  ОБРАБОТЧИКА события (повторная доставка не дублирует эффект), а
  `event_id` — идентификатор события, а не ключ повторного запроса.

## Факты стека (проверены экспериментально в этом окружении)

- `OutboxEvent` маппится и работает: save/`findByEventId`/
  `findByStatus`, переход PENDING -> PROCESSED с `processedAt` —
  проверено scratch-тестом (удалён).
- Откат `TransactionTemplate` (исключение до commit) убирает и
  бизнес-строки, и строки outbox, записанные в той же транзакции —
  проверено scratch-тестом: после rollback строки нет.
- `OperationLog` принимает произвольные `product_id` (Long без FK) —
  для задания 04–06 агрегатом служит обычное число (900001+), строка
  в `orders` не требуется.
- У `OperationLog` нет UNIQUE-ограничений: каждая «доставка»
  оставляет строку; дубли доставки заметны только по СЧЁТУ строк
  (это и есть проверка идемпотентности обработчика).

## Тесты

- `@SpringBootTest`, тесты НЕ транзакционные; реальные границы
  транзакций — `TransactionTemplate` (в фикстурах тестов) и внутри
  методов студента (H2 READ COMMITTED).
- Красная линия: в контексте нет бина `outboxService` — все 10 тестов
  падают с сообщением «Задание не реализовано».
- Состояние БД проверяется native-SELECT `JdbcTemplate` (мимо
  L1-кэша); фикстуры (товары T42-%, заказы T42-%, события T42-%,
  журнал `OUTBOX_ORDER_CREATED`) полностью удаляются в `@AfterEach`.
- Одному заданию соответствует один тест: `TASK01Test` … `TASK10Test`
  (пакет `com.example.jpalab.tasks.t42`).
