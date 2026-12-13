# Тема 45: Scenario debugging — находим и чиним баги

## Чему учит тема

Формат отличается от тем 01–44: артефакт студента — НЕ новый код, а
НАХОЖДЕНИЕ и исправление заложенного бага в реальном сценарии. Дефектный
стартовый код уже есть в `src/main/java`; тест заранее создан, красный до
исправления и зелёный после. Каждая ошибка — типичный production-сценарий
из пройденных тем 01–36 (маппинг, dirty checking, JPQL, пагинация,
bulk-запросы, проекции).

## Суть темы

- **Маппинг-баги (кейсы 01–04, 06, 14, 15, 18, 27, 31, 43, 47, 48, 49, 50)**:
  сущности кейсов живут в пакетах `com.jpalabbugs.c01` … `c27`, `c31`,
  `c47` (не входят в основной скан приложения и не влияют на темы 01–44)
  либо в `com.example.jpalab.entity` (кейсы 43, 48, 49, 50 — свои
  изолированные сущности `Case43…`/`Case48…`/`Case49…`/`Case50…`).
  Тестовый контекст кейса поднимает только сущности своего кейса:
  `@DataJpaTest(excludeAutoConfiguration = JpaRepositoriesAutoConfiguration.class)`
  + `@EntityScan("com.jpalabbugs.cXX")` на своей H2-базе (кейс 47 —
  аналогично, через `@SpringBootTest(classes = …)`).
- **Сервисные/запросные баги (кейсы 05, 07–13, 16, 17, 19, 20, 21–26,
  28–30, 32–42, 44, 45, 46, 50)**: дефект в классе сервиса или
  репозитория в `com.example.jpalab.service` / `com.example.jpalab.repository`
  (префикс `Scenario…`), работает на существующих `Product`/`Category`
  без изменения их маппинга; кейсы 21/22 используют свои
  инфраструктурные сущности (`Case21AuditLog`, `Case22Wallet`).
- **Красная линия**: до исправления каждый тест падает (контекст не
  стартует, поведенческая assertion или исключение); после исправления —
  зелёный. Тесты менять нельзя; чинится только `src/main/java`.

## Где лежат баги (стартовый код)

| Кейс | Файл с багом (src/main/java) | Тема-источник |
|------|------------------------------|---------------|
| 01 | `com/jpalabbugs/c01/Feedback.java` | 11 (жизненный цикл Entity) |
| 02 | `com/jpalabbugs/c02/Voucher.java` | 11 (генерация id) |
| 03 | `com/jpalabbugs/c03/Invoice.java` | 05 (@ManyToOne) |
| 04 | `com/jpalabbugs/c04/Box.java` | 06 (@OneToMany) |
| 05 | `com/example/jpalab/service/ScenarioPricingService.java` | 28 (dirty checking) |
| 06 | `com/jpalabbugs/c06/Playlist.java` | 06 (каскады) |
| 07 | `com/example/jpalab/repository/ScenarioCategoryReportRepository.java` | 02 (JPQL) |
| 08 | `com/example/jpalab/service/ScenarioCatalogService.java` | 08 (пагинация) |
| 09 | `com/example/jpalab/service/ScenarioStockService.java` (+ `ScenarioBulkRepository`) | 09 (@Modifying) |
| 10 | `com/example/jpalab/repository/ScenarioProductReportRepository.java` (+ `ScenarioProductReportService`) | 10 (проекции) |
| 11 | `com/example/jpalab/repository/ScenarioNativeReportRepository.java` | 11 (native queries) |
| 12 | `com/jpalabbugs/c12/LedgerEntry.java` + `LedgerConfig.java` | 27 (auditing) |
| 13 | `com/example/jpalab/service/ScenarioSpecFilterService.java` | 13 (Specifications) |
| 14 | `com/jpalabbugs/c14/Promo.java` (+ `Money.java`) | 16 (@Embedded) |
| 15 | `com/jpalabbugs/c15/Doc.java` (+ подклассы) | 14 (@Inheritance) |
| 16 | `com/jpalabbugs/c16/NoteTextConverter.java` | 20 (@Converter) |
| 17 | `com/example/jpalab/repository/ScenarioFetchReportRepository.java` (+ `ScenarioFetchReportService`) | 09 (fetch join) |
| 18 | `com/jpalabbugs/c18/Ticket.java` | 15 (@ElementCollection) |
| 19 | `com/example/jpalab/service/ScenarioPriceSyncService.java` | 19 (rollback) |
| 20 | `com/example/jpalab/service/ScenarioReserveService.java` | 23 (@Lock) |
| 21 | `com/example/jpalab/service/ScenarioAuditService.java` (+ `Case21AuditLog`) | 19 (REQUIRES_NEW) |
| 22 | `com/example/jpalab/service/ScenarioWalletTransferService.java` (+ `Case22Wallet`) | 19 (атомарность) |
| 23 | `com/example/jpalab/service/ScenarioCategoryReportService.java` | 23 (N+1) |
| 24 | `com/example/jpalab/service/ScenarioOrderItemsService.java` | 24 (LAZY-коллекция) |
| 25 | `com/example/jpalab/service/ScenarioStockCountService.java` | 25 (flush) |
| 26 | `com/example/jpalab/service/ScenarioStockLoadService.java` | 26 (батчинг) |
| 27 | `com/jpalabbugs/c27/Case27Document.java` | 27 (soft delete) |
| 28 | `com/example/jpalab/service/ScenarioProductUpdateService.java` | 28 (dirty checking) |
| 29 | `com/example/jpalab/service/ScenarioProductLookupService.java` | 29 (LAZY proxy) |
| 30 | `com/example/jpalab/service/ScenarioProductMergeService.java` | 30 (merge) |
| 31 | `com/jpalabbugs/c31/Report31.java` | 31 (orphanRemoval) |
| 32 | `com/example/jpalab/service/ScenarioStockAdjustService.java` | 08/10 (@Transactional, self-invocation) |
| 33 | `com/example/jpalab/service/ScenarioBulkPromoService.java` | 19 (bulk update) |
| 34 | `com/example/jpalab/repository/ScenarioStockValueRepositoryCustomImpl.java` | 13/16 (custom repository) |
| 35 | `com/example/jpalab/service/ScenarioKeysetCatalogService.java` | 17/20 (keyset pagination) |
| 36 | `com/example/jpalab/service/ScenarioProductItemsSyncService.java` | 07 (collection sync) |
| 37 | `com/example/jpalab/service/ScenarioOrderTotalService.java` | 05/09 (атомарность) |
| 38 | `com/example/jpalab/service/ScenarioAccountService.java` | 03 (уникальность) |
| 39 | `com/example/jpalab/service/ScenarioDiscountService.java` | 34/36 (retry) |
| 40 | `com/example/jpalab/service/ScenarioStockReservationService.java` (+ `ScenarioStockReservationRepository`) | 36 (блокировки) |
| 41 | `com/example/jpalab/service/ScenarioIdempotentCatalogService.java` | 41 (идемпотентность) |
| 42 | `com/example/jpalab/service/ScenarioOutboxEventWriter.java` | 42 (transactional outbox) |
| 43 | `com/example/jpalab/entity/Case43Invoice.java` (+ `Case43InvoiceLine.java`) | 43 (optimistic locking агрегата) |
| 44 | `com/example/jpalab/service/ScenarioProductBatchUpdateService.java` | 44 (batch update) |
| 45 | `com/example/jpalab/service/ScenarioPriceReportService.java` | 07/08/35 (пагинация + порядок) |
| 46 | `com/example/jpalab/service/ScenarioCatalogReadModelService.java` | 10 (LAZY-поле) |
| 47 | `com/jpalabbugs/c47/Case47Config.java` | 12 (auditing) |
| 48 | `com/example/jpalab/entity/Case48Account.java` | 12/38 (ограничения) |
| 49 | `com/example/jpalab/entity/Case49SlotClaim.java` (+ `ScenarioSlotClaimService.java`) | 38 (уникальность среди активных) |
| 50 | `com/example/jpalab/service/ScenarioCourseEnrollmentService.java` | 36/16 (синхронизация коллекции) |

## Кейсы

| # | Файл | Название | Сложность |
|---|------|----------|-----------|
| 1 | CASE-01.md | Entity без @Id | 1 |
| 2 | CASE-02.md | Неправильный @GeneratedValue | 2 |
| 3 | CASE-03.md | @ManyToOne без @JoinColumn | 3 |
| 4 | CASE-04.md | @OneToMany без mappedBy (двойное владение) | 4 |
| 5 | CASE-05.md | Dirty checking без save() | 5 |
| 6 | CASE-06.md | @OneToMany без cascade | 6 |
| 7 | CASE-07.md | @Query с неправильным JPQL | 7 |
| 8 | CASE-08.md | Pageable без сортировки | 8 |
| 9 | CASE-09.md | @Modifying без @Transactional | 9 |
| 10 | CASE-10.md | Проекция с LAZY-полем | 10 |
| 11 | CASE-11.md | @Query с native query | 1 |
| 12 | CASE-12.md | @Version без @EnableJpaAuditing | 2 |
| 13 | CASE-13.md | Specification с null-фильтром | 3 |
| 14 | CASE-14.md | @Embedded без @Embeddable | 4 |
| 15 | CASE-15.md | @Inheritance без @DiscriminatorColumn | 5 |
| 16 | CASE-16.md | @Converter с null | 6 |
| 17 | CASE-17.md | Fetch join с N+1 | 7 |
| 18 | CASE-18.md | @ElementCollection без @CollectionTable | 8 |
| 19 | CASE-19.md | @Transactional без rollbackFor | 9 |
| 20 | CASE-20.md | @Lock вне транзакции | 10 |
| 21 | CASE-21.md | REQUIRES_NEW внутри того же класса | 1 |
| 22 | CASE-22.md | Перевод без транзакции: операции «изолированы» | 2 |
| 23 | CASE-23.md | N+1 при выводе списка | 3 |
| 24 | CASE-24.md | LAZY-коллекция вне транзакции | 4 |
| 25 | CASE-25.md | Flush перед запросом | 5 |
| 26 | CASE-26.md | saveAll без батчинга: flush в цикле | 6 |
| 27 | CASE-27.md | Soft delete без @Where | 7 |
| 28 | CASE-28.md | Dirty checking после открепления | 8 |
| 29 | CASE-29.md | LAZY-прокси вместо реального объекта | 9 |
| 30 | CASE-30.md | merge без присвоения результата | 10 |
| 31 | CASE-31.md | orphanRemoval vs cascade remove | 1 |
| 32 | CASE-32.md | self-invocation @Transactional | 2 |
| 33 | CASE-33.md | bulk update и persistence context | 3 |
| 34 | CASE-34.md | custom repository без EntityManager | 4 |
| 35 | CASE-35.md | keyset pagination без tie-breaker | 5 |
| 36 | CASE-36.md | collection sync без проверки принадлежности | 6 |
| 37 | CASE-37.md | согласованность агрегата без атомарности | 7 |
| 38 | CASE-38.md | soft delete и уникальный email | 8 |
| 39 | CASE-39.md | optimistic retry с дублированием эффекта | 9 |
| 40 | CASE-40.md | reserve stock без блокировки | 10 |
| 41 | CASE-41.md | идемпотентная операция с повторным вызовом | 1 |
| 42 | CASE-42.md | transactional outbox без транзакции | 2 |
| 43 | CASE-43.md | optimistic locking агрегата без @Version | 3 |
| 44 | CASE-44.md | batch update с частичным сбоем | 4 |
| 45 | CASE-45.md | пагинация с фильтром и неустойчивым порядком | 5 |
| 46 | CASE-46.md | read model с LAZY-полем | 6 |
| 47 | CASE-47.md | auditing без @EnableJpaAuditing | 7 |
| 48 | CASE-48.md | целостность данных без ограничения | 8 |
| 49 | CASE-49.md | индекс без фильтра | 9 |
| 50 | CASE-50.md | синхронизация коллекции с дубликатами | 10 |

## Правила кейсов

- Ровно 50 кейсов, ровно 50 тестовых классов
  (`CASE01Test` … `CASE50Test`, пакет `com.example.jpalab.tasks.t45`),
  одному кейсу — один `@Test`.
- Difficulty 1–10, строго возрастает в пределах каждой «десятки»
  (кейсы 01–10, 11–20, 21–30, 31–40 и 41–50 идут от простого к сложному).
- Кейсы не дублируют друг друга и не выходят за границы пройденных тем
  (каждый кейс — один механизм одной темы 01–36).
- Исправление — в `src/main/java`; тесты (`src/test/java/…/
  45-scenario-debugging/`) и файлы других тем не трогаются.
- Фикстуры сервисных кейсов изолированы именами `T45-<NN>-…` и очищаются
  тестом в `@AfterEach`.

## Как проверять кейс

1. Открой файл с багом (см. таблицу выше) и найди дефект.
2. Запусти команду из блока «Тест для проверки» в файле кейса.
3. Кейс закрыт, когда тест зелёный и выполнены пункты «Критерий
   приёмки».

Решения в этой папке не раскрываются.

## Стек-факты (проверено на этом стеке: Spring Boot 3.2.5, Hibernate 6.4, H2, Java 17)

- @OneToMany без mappedBy при живой обратной @ManyToOne-ссылке (кейс 04):
  Hibernate не ругается, а добавляет в схему джойн-таблицу
  `case04_box_items` и дублирует операции с коллекцией; FK остаётся на
  стороне to-one.
- @SequenceGenerator (кейс 02): allocationSize=50 без initialValue в
  H2/Hibernate 6.4 не сдвигает первую выдачу (первый id = 1); сдвиг
  нумерации даёт именно initialValue.
- Интерфейсная проекция с элементом-сущностью LAZY-ассоциации (кейс 10):
  поле приходит null (прокси в проекцию не попадает), строки могут
  теряться — нести в плоскую проекцию нужно скаляр.
- Неявный путь p.category.name в WHERE (кейс 07) — это INNER JOIN: строки
  с null-категорией отбрасываются ДО применения OR.
- @Modifying без транзакции (кейс 09) — InvalidDataAccessApiUsageException:
  «Executing an update/delete query».
- @DataJpaTest в этом сборке Spring Boot 3.2.5 не имеет атрибутов
  entities() / repositoryExcludeFilters() — изолированный контекст
  делается через excludeAutoConfiguration + @EntityScan.
- native SQL (кейс 11): имена колонок таблицы H2 — `stock_quantity`,
  `price` и т.д. (имена Java-полей в native-запросе не работают).
- Derived query (кейсы 17, 20): имя метода с неизвестным хвостовым
  словом (findByNameLocked, findBatchByNamePrefix) разбирается Spring
  Data как путь свойства (name.locked) и роняет контекст на старте;
  надёжны только канонические ключевые слова (By..., StartingWith,...).
- Auditing (кейс 12): AuditingEntityListener получает AuditingHandler
  через СТАТИЧЕСКИЙ автовайр-кэш SpringBeanAutowiringSupport — если в
  том же JVM раньше поднимался контекст с @EnableJpaAuditing, auditing
  «проявляется» и в чужом изолированном контексте. Поэтому дефект
  кейса сделан детерминированным: слушатель не объявлен на самой
  сущности.
- @Column на POJO (кейс 14): Hibernate 6.4 роняет контекст на старте —
  «Could not determine recommended JdbcType for Java type Money».
- @Inheritance SINGLE_TABLE без @DiscriminatorColumn (кейс 15): Hibernate
  молча создаёт собственную колонку DTYPE со значениями-именами классов;
  имени колонки и значения фиксируются @DiscriminatorColumn +
  @DiscriminatorValue на корне/подклассах.
- @Converter (кейс 16): конвертер вызывается и на null; отсутствие
  null-гварда = NPE при persist (связанный с IDENTITY — сразу, без
  flush).
- @ElementCollection без @CollectionTable (кейс 18): Hibernate кладёт
  элементы в таблицу `<таблица_сущности>_<поле>` (case18_ticket_labels)
  с колонкой-значением под именем поля — молча, без ошибок.
- @Transactional без rollbackFor (кейс 19): checked-исключение не
  откатывает транзакцию — изменения до броска ошибки закоммичиваются.
- @Lock PESSIMISTIC_WRITE вне транзакции (кейс 20): Spring Data
  превращает вызов в InvalidDataAccessApiUsageException «Query requires
  transaction be in progress»; в транзакции блокировка строки держится
  до COMMIT, второй поток ждёт и видит списанный остаток.
- REQUIRES_NEW через прямой вызов внутри того же класса (кейс 21):
  self-invocation обходит прокси — отдельная транзакция не возникает,
  запись аудита откатывается вместе с основной операцией (count = 0).
- `repository.save(...)` вне явной транзакции (кейс 22): каждая запись
  закоммичена собственной (авто-)транзакцией; контроль, упавший ПОСЛЕ
  записи, откатить её уже не может (суммарный баланс уходит в -50).
- LAZY-коллекция после завершения транзакции (кейс 24): обращение —
  LazyInitializationException «could not initialize proxy - no Session»
  (ошибка, а не failure).
- `FlushModeType.COMMIT` (кейс 25): native-SELECT в той же транзакции
  не видит отложенный INSERT, пока не выполнен явный flush.
- Батчинг (кейс 26): с включённым `hibernate.jdbc.batch_size=10` и
  без flush в цикле 30 SEQUENCE-INSERT-ов = ОДНО SQL-выражение по
  SqlCapture (prepared statement создаётся один раз на батч-окно
  сущности); явный `em.flush()` после каждой записи разбивает их на
  30 отдельных выражений.
- @Where (кейс 27): `deleted = false` подставляется в JPQL-загрузки и
  `em.find`; native-запросы не знают о фильтре и видят обе строки.
- Изменение detached-сущности (кейс 28): DML не выполняется, в памяти
  новое значение, в БД — старое (10 вместо 42).
- `em.getReference` (кейс 29): прокси создаётся и для несуществующего
  id (метод никогда не вернёт null); при срабатывании assertion
  AssertJ вызывает `toString()` прокси вне сессии —
  LazyInitializationException (ошибка, а не failure).
- `em.merge` (кейс 30): возвращает управляемую копию и не изменяет
  переданный detached-объект; правки исходника после merge теряются —
  в БД остаётся промежуточное значение (77 вместо 88).
- orphanRemoval (кейс 31): на этом стеке orphan-удаление ребёнка,
  вынутого из коллекции управляемого родителя, выполняется ТОЛЬКО при
  `orphanRemoval = true` + каскаде PERSIST/MERGE у коллекции;
  `cascade = REMOVE` (с или без orphanRemoval) orphan-DELETE не даёт.
- self-invocation (кейс 32): `@Transactional`-метод, вызванный через
  `this`, транзакцию не открывает — OperationRequiredException
  (TransactionRequiredException, ошибка, а не failure); фиксация —
  вызов через прокси (self-injection).
- bulk update (кейс 33): `@Modifying`-UPDATE не трогает persistence
  context; последующая запись того же сущности перезапишет bulk-изменение
  (в БД 119.90 вместо 129.90).
- custom repository (кейс 34): поле `EntityManager` в `*Impl` без
  `@PersistenceContext` не инжечтируется (NPE на вызове); контекст
  при этом стартует — падение в точке вызова, а не на старте.
- keyset pagination (кейс 35): сортировка по неединственному полю без
  tie-breaker теряет строки на границе страницы с равными значениями
  (всего 8 вместо 11, две строки потеряны).
- collection sync (кейс 36): массовая перепись элементов без проверки
  принадлежности (item → product) пишет чужое значение (999 на другом
  продукте).
- атомарность (кейс 37): без `@Transactional` исключение после `save`
  заказа оставляет частичное состояние (заказ=1, строк=0, остаток=10).
- soft delete (кейс 38): уникальность email — ограничение БД; `@Where`
  прячет строку только от JPA, но не от базы — повторная регистрация с
  тем же email = DataIntegrityViolationException.
- optimistic retry (кейс 39): повтор всего метода (включая применение
  скидки) дублирует бизнес-эффект — итог 81.00 вместо 90.00.
- reserve stock (кейс 40): две параллельные транзакции
  find→проверка→save видят один и тот же остаток — перерасход (остаток
  = -3 вместо 0); фиксация — блокирующее чтение строки (PESSIMISTIC_WRITE).
- идемпотентность (кейс 41): `Product.externalSku` — UNIQUE-колонка
  (тема 41): «повторный вызов» без get-or-create падает нарушением
  UNIQUE при повторной доставке из фида.
- outbox (кейс 42): `@Transactional(propagation = REQUIRES_NEW)` на
  записи события отключает её от внешней транзакции: событие
  закоммичено, а заказ откатился — «сиротское» событие в журнале.
- optimistic locking агрегата (кейс 43): версии нужны на тех строках,
  которые реально обновляют; устаревший merge агрегата без @Version
  молча затирает чужое изменение строки (lost update, без
  ObjectOptimisticLockingFailureException). Важно: устаревшая копия
  несёт ИНИЦИАЛИЗИРОВАННУЮ коллекцию строк — merge несёт их состояние
  в UPDATE; неинициализированная LAZY-коллекция в merge строки не
  затрагивает.
- batch update (кейс 44): `try/catch` вокруг итерации цикла
  проглатывает сбой строки — пакет частично применяется и
  закоммичивается; `@Transactional` откатывает только то, что
  ВЫШЛО наружу.
- пагинация (кейс 45): «дедупликация» страницы по ключу сортировки
  (цене) через `LinkedHashMap.put(price, product)` выбрасывает товары,
  делящие цену; ключ сортировки ≠ идентификатор.
- read model (кейс 46): вызов `@Transactional`-метода из
  НЕтранзакционного метода открывает и ЗАКРЫВАЕТ сессию к концу
  вызова; последующее чтение LAZY-прокси = LazyInitializationException
  (ошибка, а не failure).
- auditing (кейс 47): два независимых факта. (1) `@LastModifiedDate`
  заполняется только при реальном UPDATE строки — без @Version (или
  другого изменения) UPDATE не исполняется и аудит не срабатывает.
  (2) spring-aspects регистрирует ГЛОБАЛЬНЫЙ AspectJ-аспект
  AnnotationBeanConfigurerAspect: если в том же JVM раньше стартовал
  контекст с @EnableJpaAuditing (основное приложение), он проинжектит
  AuditingHandler во ВСЕ инстансы AuditingEntityListener — чужой
  auditing «проявляется» и в изолированном модуле. Поэтому тест
  кейса проверяет собственный AuditingHandler именно в модульном
  контексте (детерминировано в обоих порядках запуска).
- целостность (кейс 48): проверка «сначала спроси, потом вставь» в
  сервисе не защищает от прямого SQL; без unique-колонки дубликат
  номера вставляется (DataIntegrityViolationException не возникает).
- индекс без фильтра (кейс 49): UNIQUE-индекс H2 не знает про
  `active` — неактивная строка с тем же ключом блокирует новую; при
  освобождении ключа (claim_key = NULL) внутри одной транзакции
  учти порядок flush: INSERT новой строки исполняется ДО UPDATE
  старой, без saveAndFlush — нарушение уникальности.
- синхронизация с дубликатами (кейс 50): `List`-коллекция @ManyToMany
  допускает второй элемент-ту-же-сущность: в промежуточной таблице
  case50_course_students — две строки на студента (DataIntegrityViolation
  при flush или дубль); дедупликация — на границе синхронизации.
