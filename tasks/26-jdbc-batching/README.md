# Тема 26. JDBC batching и saveAll()

Тема про то, КАК Hibernate отправляет накопленный SQL в базу: по одному
выражению на строку или пакетами (JDBC batch). Ключевая идея: при
включённом `hibernate.jdbc.batch_size` Hibernate не отправляет каждый
INSERT/UPDATE сразу, а копит их в одном prepared statement и раз в
batch_size строк выполняет `PreparedStatement.executeBatch()` —
30 вставок превращаются в 3 батча, а не в 30 отдельных выражений.
Всё строится на трёх инфраструктурных сущностях: `StockMove`
(SEQUENCE + `@BatchSize(size = 10)`, таблица `stock_moves`),
`StockMoveIdentity` (IDENTITY + `@BatchSize(size = 10)`, таблица
`stock_moves_identity`) и `StockNote` (SEQUENCE, таблица
`stock_notes`), а также на существующей сущности `Product`
(IDENTITY + `@Version`). Все сценарии — в честных транзакциях
(`TransactionTemplate`), а не в транзакционном тесте: flush/commit
реальные.

## Теория в одном абзаце

Один «логический» INSERT в JPA (persist + flush) не обязан стать одним
SQL-выражением. Если включено батчинг (`hibernate.jdbc.batch_size > 0`)
и идентификатор позволяет отложить INSERT (SEQUENCE/POOL), Hibernate
наполняет prepared statement до batch_size строк (`addBatch`) и одной
командой `executeBatch()` отправляет весь пакет; последний неполный
пакет тоже выполняется. IDENTITY-идентификатор исключение: INSERT
выполняется немедленно (нужен сгенерированный id), поэтому батчится
только UPDATE/DELETE. Флаги `hibernate.order_inserts` /
`hibernate.order_updates` переупорядочивают очередь действий при flush:
действия группируются ПО ТАБЛИЦАМ (чтобы батчи были однородными) —
чередуемые persist «заметка, движение, заметка, движение...» уходят в
SQL не чередованием, а одним блоком INSERT первой таблицы и одним блоком
INSERT второй. «Сколько выражений» видно в перехваченном SQL
(SqlCapture) и в статистике Hibernate; а «сколько настоящих
`executeBatch()`» — только в перехвате JDBC (собственный
ConnectionProvider-прокси).

## Что в теме

- базовая линия: без batch_size 20 INSERT = 20 SQL-выражений;
- включение batch_size=10: 30 INSERT одной сущности = 1 SQL-выражение,
  а логических вставок в статистике по-прежнему 30;
- IDENTITY-ключ: batch_size и @BatchSize не помогают — каждый INSERT
  отдельным SQL (20 строк = 20 выражений);
- dirty-UPDATE managed-сущностей тоже батчатся: 20 UPDATE = 1
  SQL-выражение;
- развенчанный миф: @Version НЕ отменяет батчинг UPDATE в Hibernate 6 —
  20 версионных UPDATE = 1 SQL-выражение;
- order_inserts=true: чередуемые persist двух сущностей в SQL
  превращаются в два цельных блока INSERT по таблицам;
- order_updates=true: чередуемые dirty-правки двух сущностей в SQL
  превращаются в два цельных блока UPDATE по таблицам;
- собственный SessionFactory + собственный ConnectionProvider:
  настоящий счётчик `executeBatch()` — 25 INSERT при batch_size=10 =
  3 батча (10+10+5);
- полный отчёт: INSERT-батчи и UPDATE-батчи + логические UPDATE из
  статистики Hibernate;
- финальный контраст: SEQUENCE-вставки в ceil(n/10) батчей,
  IDENTITY-вставки — ни одного executeBatch.

## Важные факты стека (проверены экспериментально)

- Среда: Hibernate 6.4.4, Java 17, Spring Boot 3, H2, JPA 3.1.
  Тесты темы — `@SpringBootTest` БЕЗ транзакции: сценарий выполняется
  в собственной транзакции (`TransactionTemplate` внутри метода
  студента), поэтому flush/commit — реальные.
- Глобальный `hibernate.jdbc.batch_size` в `application.properties`
  НЕ включён (по умолчанию батчинг выключен — базовая линия
  «1 строка = 1 SQL»). Контекст с включённым батчингом дают сами
  тесты: `@SpringBootTest(properties = "spring.jpa.properties.hibernate.jdbc.batch_size=10")`.
  Флаги `hibernate.order_inserts` / `hibernate.order_updates` —
  аналогично, в свойствах тестов.
- `@BatchSize(size = 10)` стоит на `StockMove` и `StockMoveIdentity`
  и задаёт размер батча для сущности; работает только вместе с
  включённым глобальным `jdbc.batch_size`.
- SEQUENCE-идентификатор: INSERT откладывается до flush и батчится.
  IDENTITY-идентификатор: INSERT немедленный, батчится никогда
  (даже UPDATE/DELETE IDENTITY-сущностей батчатся — ограничение
  только на вставки).
- В Hibernate 6 версионные (@Version) UPDATE батчатся по умолчанию —
  «ловушка версионирования» из старых версий здесь не воспроизводится;
  это задание 05 проверяет именно как факт.
- Перехват SQL — инфраструктура `com.example.jpalab.sql.SqlCapture`
  (StatementInspector, зарегистрирована в application.properties).
  Перехват идёт ПО ВЫПОЛНЕНИЮ выражения: один prepared statement,
  выполненный N раз как батч, — ОДНО выражение в `statements()`,
  а не N. Поэтому «число INSERT-выражений» в перехваченном SQL —
  честный индикатор батчинга для заданий 01–07.
- Задания 08–10 не используют SqlCapture: они проверяют число
  ИСТИННЫХ `executeBatch()` на JDBC-уровне — студент собирает
  собственный SessionFactory (H2 in-memory, `create-drop`, свой
  `hibernate.jdbc.batch_size`) и регистрирует собственный
  ConnectionProvider, который оборачивает Connection в
  `java.lang.reflect.Proxy` и считает вызовы `executeBatch()`
  у проксированных PreparedStatement.
- В Hibernate 6.4 интерфейс провайдера —
  `org.hibernate.engine.jdbc.connections.spi.ConnectionProvider`,
  он наследует `Wrapped` (методы `isUnwrappableAs` / `unwrap`)
  и требует `supportsAggressiveRelease()`; регистрация —
  `StandardServiceRegistryBuilder.addService(ConnectionProvider.class, ...)`.
- DDL `create-drop` идёт через `Statement` (не PreparedStatement),
  `select next value for ...` — через `executeQuery`; оба вида
  выражений не трогают счётчик executeBatch.

## 10 заданий в порядке роста сложности

| № | Сложность | Тема |
|---|-----------|------|
| 01 | 1/10 | saveAll без батчинга: 20 строк = 20 SQL-выражений |
| 02 | 2/10 | batch_size=10: 30 INSERT = 1 SQL-выражение, логических — 30 |
| 03 | 3/10 | IDENTITY: батчинг вставок невозможен |
| 04 | 4/10 | Dirty-UPDATE managed-сущностей батчатся: 20 UPDATE = 1 SQL |
| 05 | 5/10 | @Version не отменяет батчинг UPDATE (Hibernate 6) |
| 06 | 6/10 | order_inserts: INSERT сгруппированы по таблицам |
| 07 | 7/10 | order_updates: UPDATE сгруппированы по таблицам |
| 08 | 8/10 | Собственный ConnectionProvider-прокси: счётчик executeBatch() |
| 09 | 9/10 | Отчёт: INSERT-батчи + UPDATE-батчи + логические UPDATE |
| 10 | 10/10 | SEQUENCE батчится, IDENTITY — ни одного executeBatch |

## Артефакт темы

Сервис `com.example.jpalab.service.JdbcBatchingService` (имя бина —
`jdbcBatchingService`) с 10 методами (сигнатуры — в «Стартовом коде»
каждого задания). Задания накопительные: сервис создаётся в задании
01 и пополняется методами по мере выполнения. Методы заданий 01–07
работают через Spring-контекст (репозитории + `TransactionTemplate`),
методы 08–10 строят собственный SessionFactory под своим
ConnectionProvider-прокси и не зависят от контекста.

## Правила проекта

- Решения писать только в `src/main/java`; каталога `answers/` нет.
- `mvn test-compile` — сборка; `bash verify-links.sh` — проверка
  команд в TASK-файлах; точные команды запуска — в каждом TASK-XX.md.
- Тесты темы — `@SpringBootTest` не-транзакционные; сценарные
  транзакции — `TransactionTemplate`; число SQL-выражений —
  `SqlCapture` + `BatchingSupport` (помощник для счёта DML по
  таблицам и переключений между таблицами, уже в `src/test`).
- Перед каждым вызовом студента тест делает `SqlCapture.start()`,
  после — `stop()`, затем читает `statements()`.

## Разграничение с другими темами

- Flush и ActionQueue (тема 25): там — В КАКОМ ПОРЯДКЕ действия
  выполняются при flush; здесь — в какие JDBC-пакеты этот SQL
  складывается и как меняется число реально выполненных выражений.
- Транзакции (тема 19): там — границы и атомарность; здесь батчинг
  как этап отправки SQL ВНУТРИ уже готовой транзакции.
- N+1 и кэши (темы 21–23): не пересекаются; счётчики здесь —
  «сколько SQL-выражений / executeBatch», а не «сколько SELECT».
- Second-level cache (тема 22): в теме 26 кэш не используется —
  все данные свежие, батчинг измеряется на DML.
