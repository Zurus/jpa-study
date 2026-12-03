# PROGRESS — jpa-lab

> Рабочее состояние проекта. Последнее обновление — после создания темы 27
> (27-soft-delete) по явному запросу.

## Текущий статус

- Границы: JavaRush Java 8 → Spring Data JPA (практика темы «JPA»).
- Стек: Java 17, Spring Boot 3.2.x, Spring Data JPA / Hibernate 6, H2,
  Maven, JUnit 5, AssertJ, Lombok, Validation, Flyway.
- Модель обучения: красный до реализации, зелёный после корректной
  реализации. Каждое задание проверяется заранее созданным unit-тестом,
  который красный до студента и зелёный после. Тест не раскрывает решение.
- Студентский артефакт — реальный метод или класс в `src/main/java`;
  тест вызывает его отражённо через `TaskTestSupport`.
- `answers/`: не создаётся и не заполняется.

## Состояние (после аудита и создания тем 13–27)

- Текущий охват: 27 тем (01–27), по 10 заданий = 270 заданий и 270
  заранее созданных unit-тестов; пакеты тестов `com.example.jpalab.tasks.t01`…`t27`.
- Тестовые классы: `src/test/java/com/example/jpalab/tasks/<тема>/TASK01Test.java`…`TASK10Test.java`;
  пакеты Java `com.example.jpalab.tasks.t01`…`t27`.
- Стартовый код: сущности `Product` / `Category` / `Tag` (у `Product` —
  `tags: Set<String>` и `attributes: Map<String,String>` через
  `@ElementCollection`, тема 15, и `productTags: Set<Tag>` — владелец
  `@ManyToMany`, таблица `product_tag_link`, тема 16; у `Tag` —
  `products: Set<Product>` с `mappedBy = "productTags"`),
  иерархия темы 17: `BaseEntity` (`@MappedSuperclass`: `id`, `createdAt`),
  `DigitalProduct` (`downloadUrl`), `PhysicalProduct` (`weight`),
  тема 18: `Money` (`@Embeddable`: `amount`, `currency`),
  `ProductStatus` (ACTIVE/INACTIVE/DISCONTINUED), `DiscountType`
  (PERCENT/FIXED), `Offer` (таблица `offer`: `basePrice` —
  `@Embedded Money`, `status` — `@Enumerated(STRING)`, `discountType`
  — без аннотаций; у `Product` — `status: ProductStatus`),
  `ProductRepository` (JpaRepository + JpaSpecificationExecutor +
  findByCategory + ProductSummary), пустые `CategoryRepository`,
  `TagRepository`, `OfferRepository`, `BookRepository` (тема 22),
  сущность `Book` (тема 22: `id`/`title`/`price`, `genres: Set<String>`
  — LAZY `@ElementCollection`, таблица `book_genres`; без `@Cache`),
  сущности темы 26: `StockMove` (SEQUENCE + `@BatchSize(size = 10)`,
  `stock_moves`), `StockMoveIdentity` (IDENTITY + `@BatchSize(size = 10)`,
  `stock_moves_identity`), `StockNote` (SEQUENCE, `stock_notes`) и
  репозитории `StockMoveRepository`/`StockMoveIdentityRepository`
  (findBySymbol), `StockNoteRepository` (пустой),
  тема 27: `Memo` (таблица `memos`: `id` (IDENTITY), `title`
  (`unique`), `body`, `deleted` — БЕЗ `@SQLDelete`/`@Where`, их
  добавляет задание 01; фабрика `Memo(title, body)`), `MemoRepository`
  (`findByTitleContaining`, `findByTitleStartingWith`),
  сервисы-заготовки
  (`ProductService`, `ProductLifecycleService`, `ProductVersioningService`,
  `ProductCriteriaService`, `ProductElementCollectionService`,
  `ProductTagService`, `ProductHierarchyService`, `OfferService`).
- Стартовые методы в репозиториях, раскрывающие решения, удалены
  (в т.ч. «примерные» методы и 14 legacy-тестов, их использующих).
- Все 260 тестов отрабатывают модель «красный до / зелёный после»:
  в базовом состоянии все 260 красные («Задание не реализовано»);
  тема 20 дополнительно проверена «зелёным»: с эталонной реализацией
  (временно добавленной в src/main и затем удалённой) все 10 тестов
  зелёные, стабильно в 3 повторных прогонах; тема 21 проверена
  аналогично: с эталонным `ProductCacheService` (временно в src/main,
  затем удалён) все 10 тестов зелёные, стабильно в 2 прогонах;
  тема 22 проверена аналогично: с эталонным `BookCacheService` +
  `@Cache` на `Book` (временно в src/main, затем удалены) все 10
  тестов зелёные, стабильно в 2 прогонах, плюс прогон
  промежуточного состояния (READ_WRITE, до задания 08): задачи 01–07
  и 09–10 зелёные, задача 08 красная (AccessType ≠ TRANSACTIONAL);
  тема 23 проверена аналогично: с эталонной реализацией (методы
  репозиториев/сервисов, DTO и `@BatchSize(size = 2)` на `Tag.products`
  — временно в src/main, затем удалены) все 10 тестов зелёные,
  стабильно в 2 прогонах, плюс полный прогон `mvn test` с эталоном:
  230 тестов, 217F/3E — ровно базовая линия, регрессий нет;
  тема 24 проверена аналогично: с эталонной реализацией
  (`CollectionBehaviorService` + 4 record-DTO +
  `CategoryRepository#findByNameContaining` с `@EntityGraph` —
  временно в src/main, затем удалены) все 10 тестов зелёные,
  плюс полный прогон `mvn test` с эталоном: 240 тестов, 227F/3E —
  ровно базовая линия, регрессий нет; тема 25 проверена аналогично:
  с эталонной реализацией (`ActionQueueService` — временно в
  src/main как scratch-бин `actionQueueService`, затем удалён) все
  10 тестов зелёные, плюс полный прогон `mvn test` с эталоном —
  без регрессий (3E базовой линии 17/18 сохраняются, новых не
  появляется); тема 26 проверена аналогично: с эталонной
  реализацией (`JdbcBatchingService` со встроенным
  ConnectionProvider-прокси, считающим executeBatch — временно
  в src/main, затем удалён) все 10 тестов зелёные, плюс полный
  прогон `mvn test` с эталоном: 260 тестов, 247F/3E — ровно
  базовая линия, регрессий нет; тема 27 проверена аналогично:
  с эталонной реализацией (`SoftDeleteService` + `@SQLDelete`/
  `@Where` на `Memo` — временно в src/main, затем удалены) все
  10 тестов зелёные, стабильно в 2 прогонах, плюс полный прогон
  `mvn test` с эталоном: 270 тестов, 257F/3E — ровно базовая
  линия, регрессий нет.
- Все `tasks/*/README.md` и `TASK-XX.md` в одном формате: стартовый код,
  точная команда `mvn -Dtest=<класс>#<метод>`, критерий приёмки,
  подсказка без решения.
- `verify-links.sh` проверяет все 270 ссылок на тесты: ошибок 0.

## Темы (текущий охват)

### 01. Репозиторные запросы (10)
`ProductRepository`: 10 derived-методов с `@Transactional(readOnly = true)`.

### 02. JPQL (10)
`ProductRepository`: 10 `@Query` JPQL.

### 03. Нативные запросы (10)
`ProductRepository`: 10 `@Query(nativeQuery = true)`.

### 04. Агрегация (10)
`ProductRepository`: 10 `@Query` с `GROUP BY`/`HAVING`.

### 05. @ManyToOne (10)
`ProductLifecycleService`: 10 методов (категории, каскады, flush/clear,
наличие категорий).

### 06. @OneToMany (10)
`ProductLifecycleService`: 10 методов ( mappedBy, orphanRemoval,
обновление связей, статистика категорий).

### 07. N+1 (10)
`ProductLifecycleService`: 10 методов (fetch join, @EntityGraph,
сравнение SQL-вызовов).

### 08. Пагинация (10)
`ProductRepository` + `ProductLifecycleService`: Page/Pageable, slice,
count, границы страниц, Pageable.from.

### 09. Модифицирующие запросы (10)
`ProductRepository`: 10 `@Modifying` JPQL.

### 10. Проекты (10)
`ProductRepository`: 10 `@Query` с проекциями
(конструктор/интерфейс/new, ORDER BY на проекции).

### 11. Жизненный цикл (10)
`ProductVersioningService` + `ProductRepository`: persist/merge,
transient/detached, @Version.

### 12. Продвинутые темы (10)
`ProductRepository` + `ProductLifecycleService`: @Lob, @Transient,
расширения/конвертеры, @DynamicUpdate/@DynamicInsert,
@Where/@SQLRestriction, @SQLDelete (без мягкого удаления — тема 29).

### 13. Specification (10)
Студентский артефакт: `com.example.jpalab.repository.ProductSpecifications`
(публичный класс без аргументов, 10 статических методов,
возвращают `Specification<Product>`): точное имя; цена;
null-фрагмент; AND (join по категории); OR; NOT (isNotNull + not like);
3 опциональных фильтра (null-guard); join по категории + Pageable;
precedence `name AND (price OR stock)`; открытый диапазон + категория
(null-категория при пустом имени).

### 14. Criteria API (10)
Студентский артефакт: методы
`com.example.jpalab.service.ProductCriteriaService` (стартовый код —
`@Service` + `@PersistenceContext EntityManager`, методов нет):
`findByName(String)`; `findPriceBetween(BigDecimal, BigDecimal)`;
`findNamesByStockAtLeast(int)` (скалярный `List<String>`);
`findByCategoryName(String)` (inner join);
`findByCategoryNameLeftJoin(String)` (left join, null-фильтр);
`findSortedPriceDescNameAsc(BigDecimal)` (price DESC + name ASC);
`findDynamic(List<String>, BigDecimal, boolean)` (динамический where);
`sumPricesInCategory(String)` (`CriteriaQuery<BigDecimal>`);
`findInCategoriesWithPriceAtLeast(BigDecimal)` (subquery, без null-категорий);
`findCategoryNamesWithAveragePriceAtLeast(BigDecimal)`
(group by + having, скалярный `List<String>`).

### 15. Элементные коллекции @ElementCollection (10)
Студентский артефакт: методы
`com.example.jpalab.service.ProductElementCollectionService` (стартовый код —
`@Service` + `@PersistenceContext EntityManager`, методов нет);
стартовый код сущности: у `Product` добавлены
`tags: Set<String>` (`@ElementCollection`, таблица `product_tags`) и
`attributes: Map<String, String>` (`@ElementCollection` + `@MapKeyColumn`,
таблица `product_attributes`, обе с `@Builder.Default`):
`addTag(Long, String)`; `removeTag(Long, String)`;
`setAttribute(Long, String, String)`; `removeAttribute(Long, String)`;
`findProductIdsByTag(String)` (join по Set); `findProductIdsByAttribute(String, String)`
(KEY(a)/VALUE(a)); `findProductIdsWithAnyTag(List)` (union + защита пустого списка);
`syncTags(Long, Set)` (полная замена); `updateAttributes(Long, Map)` (merge, не replace);
`persistProductWithPreparedCollection(Product)` (дефолтный каскад PERSIST
элементных коллекций). Ловушки проверены эмпирически: add-only sync → T08
красный; full-replace update → T09 красный.
Важный факт Hibernate 6: путь `a.key`/`a.value` по элементной Map не
поддерживается (UnknownPathException); работают функции `KEY(a)`/`VALUE(a)`.

### 16. @ManyToMany (10)
Студентский артефакт: методы
`com.example.jpalab.service.ProductTagService` (стартовый код —
`@Service` + `@PersistenceContext EntityManager`, методов нет);
стартовый код сущностей: `Tag` (`id`, `name`, `products: Set<Product>` —
`mappedBy = "productTags"`) и поле-владелец `Product.productTags: Set<Tag>`
(`@ManyToMany` + `@JoinTable(name = "product_tag_link")`); пустой
`TagRepository`. Имя поля — `productTags`, потому что `tags` в `Product`
уже занято строковой коллекцией темы 15:
`addTagToProduct(Long, Tag)`; `removeTagFromProduct(Long, Tag)`;
`linkBothSides(Long, Tag)` (двунаправленная согласованность в PC);
`unlinkBothSides(Long, Tag)`; `deleteTagKeepsProducts(Long)` (cascade = NONE,
сначала обрыв связей со стороны владельца; `tag.getProducts()` может быть
stale — надёжнее JPQL-join); `findProductIdsByTagName(String)`;
`findAllWithTags()` (LEFT JOIN FETCH, ровно 1 SQL — N+1 на `@ManyToMany`);
`findProductsSharingTagWith(Long)` (distinct, сам продукт исключён);
`findSharedTagNames(Long, Long)` (пересечение, симметрично);
`syncProductTags(Long, Set)` (полная замена связей). Ловушки проверены
эмпирически: одно-стороннее link/unlink → T03/T04 красные; наивный
`em.remove(tag)` → T05 красный (FK на `product_tag_link`); fetch без join
→ T07 красный (1+N запросов); включение самого продукта → T08 красный;
add-only sync → T10 красный.

### 17. Наследование сущностей (10)
Студентский артефакт: методы
`com.example.jpalab.service.ProductHierarchyService` (стартовый код —
`@Service` + `@PersistenceContext EntityManager`, методов нет);
стартовый код сущностей: `BaseEntity` (`@MappedSuperclass`: `id`,
`createdAt`), `DigitalProduct` (`downloadUrl`), `PhysicalProduct`
(`weight`); иерархии `com.example.jpalab.entity.vehicle.*` (JOINED)
и `com.example.jpalab.entity.document.*` (TABLE_PER_CLASS) создаёт
студент (тесты находят их через `TaskTestSupport.newInstance` + рефлексию):
`saveDigitalProduct(String, LocalDateTime)`;
`savePhysicalProduct(Double, LocalDateTime)`; перевод основной
иерархии на SINGLE_TABLE (аннотации: `@Entity`-корень, `@Inheritance`,
`@DiscriminatorColumn(name = "ptype")`, таблица `products_base`);
`@DiscriminatorValue("DIGITAL")`/`"PHYSICAL"`;
`findAllProducts()` (полиморфный запрос по корню, порядок по id);
`findPhysicalProductIdsByWeightAtLeast(Double)`; иерархия
Vehicle/Car/Bus (persist = 2 prepared statement, дискриминатор `vtype`);
иерархия Document/PdfDocument/OdtDocument (SEQUENCE вместо IDENTITY,
полиморфный запрос = 1 UNION);
`findDigitalProductIdsWithoutDownloadUrl()` (NULL-ловушка
полиморфной таблицы); `persistStatementCounts()`
(singleTable=1, joined=2, tablePerClass=2). Ловушки проверены
эмпирически: JOINED вместо SINGLE_TABLE → T03 красный; без
`@DiscriminatorValue` → T04 красный (в колонке имя класса, а не
значение); SINGLE_TABLE у Vehicle → T07 красный (1 prepared statement);
нативный SQL без дискриминатора → T09 красный. Важные факты
Hibernate 6: `@Inheritance` на `@MappedSuperclass` игнорируется
(корень обязан быть `@Entity`); TABLE_PER_CLASS несовместим с
IDENTITY (требуется SEQUENCE).

### 18. Embedded-типы и конвертеры (10)
Студенческий артефакт: методы
`com.example.jpalab.service.OfferService` (стартовый код —
`@Service` + `@PersistenceContext EntityManager`, методов нет):
`saveOffer(String, Money, ProductStatus)`;
`sumBaseAmountByCurrency(String)` (JPQL-сумма по пути
`basePrice.amount` с фильтром по `basePrice.currency`, пустое
множество → null); аннотации на `Offer`: `@AttributeOverrides`
у `basePrice` (`base_amount`/`base_currency`, дефолтные
`amount`/`currency` исчезают), второй `@Embedded Money`
`discountedPrice` (`discount_amount`/`discount_currency`),
`lastKnownStatus` — `@Enumerated(EnumType.ORDINAL)` (0/1/2 в
колонке), `total` — `@Convert` `MoneyTextConverter` (одна
текстовая колонка "сумма валюта"), `priceRange` — `@Embedded`
`com.example.jpalab.entity.PriceRange`; созданные студентом
`ProductStatusConverter` (нижний регистр, явный `@Convert` только
на `Offer.status`; контроль: `Product.status` остаётся
`DISCONTINUED`), `DiscountTypeConverter` (PERCENT→"P",
FIXED→"F", `@Converter(autoApply = true)` — поле без аннотаций),
`MoneyTextConverter` и вложенный `@Embeddable PriceRange`
(min/max Money, overrides внутри класса). Задания 02–09
накопительные. Ловушки проверены эмпирически: второй @Embedded
без overrides → T03 красный (колонка не найдена); STRING вместо
ORDINAL → T04 красный (в колонке имя, а не номер); @Embedded
вместо @Convert для total → T07 красный (колонки TOTAL нет).
Важные факты: явный `@Enumerated` на поле имеет приоритет над
auto-apply-конвертером (auto-apply не «протекает» в аннотированные
поля); H2 хранит ORDINAL как TINYINT (native-SELECT отдаёт Byte,
а не Integer).

### 19. `@Transactional`: propagation и rollback (10)
Студенческий артефакт: методы
`com.example.jpalab.service.ProductService` (стартовый код —
`@Service` + `ProductRepository`, методов темы нет) + созданные
студентом исключения `com.example.jpalab.exception.PriceSyncException`
(`extends RuntimeException`, задание 02) и
`com.example.jpalab.exception.OverstockLimitException` (`extends
Exception`, checked, задание 06):
`transferStock(Long, Long, int)` (атомарность: получатель пишется и
flush-ится первым, проверка «не уйти в минус» — в памяти ДО flush
источника; `@PositiveOrZero` иначе перехватит отрицательный остаток на
flush); `bulkUpdatePrices(int, BigDecimal)` (`noRollbackFor =
PriceSyncException.class` — цены закоммичены несмотря на
RuntimeException); `createProductWithCategory(String, String)`
(REQUIRES_NEW — commit переживает rollback внешней); `moveProductToCategory(Long, String)`
(MANDATORY — без транзакции `IllegalTransactionStateException`, тело
не выполняется); `updateProductPrice(Long, BigDecimal)` (REQUIRED —
изменение умирает вместе с транзакцией вызывающего, контраст к 03);
`adjustStock(Long, int)` (`rollbackFor = OverstockLimitException.class`
— checked-исключение откатывает, по умолчанию бы закоммитилось);
`transferStockCommittedFirst(Long, Long, int)` (без `@Transactional`:
перенос в `TransactionTemplate`, commit до последующего
`IllegalStateException`); `previewStockAfterPromo(Long, int)`
(`readOnly = true` — подсказка, а не guard: метод просто не
модифицирует managed-сущность); `transferStockSafely(Long, Long, int)`
(внешний `@Transactional` + внутренняя REQUIRES_NEW-граница —
declarative self-вызов или программный `TransactionTemplate` с явной
`DefaultTransactionDefinition`; сбой внутренней откатывает только её,
внешняя закоммитит `Order`-лог и вернёт false); `processStockTransfers(Long, Long, List<Integer>, int)`
+ `transferStockAtomically(Long, Long, int, int)` (каждая операция —
собственная REQUIRES_NEW-транзакция через self-прокси; сбой одной
откатывает только её). Все тесты — `@SpringBootTest` и НЕ
транзакционные: реальные транзакции только через
`TransactionTemplate` (автоконфигурированный `PlatformTransactionManager`),
состояние БД — native-SELECT. Ловушки проверены эмпирически: без
`@Transactional` (T01), без `noRollbackFor` (T02), REQUIRED вместо
REQUIRES_NEW (T03), REQUIRED вместо MANDATORY (T04), REQUIRES_NEW
вместо REQUIRED (T05), без `rollbackFor` (T06), `@Transactional`
вместо template (T07), writable-реальная запись (T08), без внутренней
границы (T09), REQUIRED вместо REQUIRES_NEW внутри (T10) — все дают
красный тест. Важные факты стека: MANDATORY без транзакции бросает
`IllegalTransactionStateException` (а не `NoTransactionException`, его
в Spring 6 нет); `JpaTransactionManager` не поддерживает NESTED/
savepoints (JpaDialect), Hibernate 6 не имеет `Session.savepoint`,
`em.unwrap(Connection.class)` недоступен — «откат только внутренней
части» строится внутренней REQUIRES_NEW-транзакцией; dirty-UPDATE
managed-сущности в readOnly-транзакции молча не записывается
(без исключения), `persist` в ней работает.

### 20. Пессимистичная блокировка (10)
Студенческий артефакт: `ProductRepository#findByNamePessimisticWrite(String)`
и `#findByNamePessimisticRead(String)` (`@Lock` + `@Query`, задания 01–02)
+ методы `ProductService`: `reserveStock(Long, int)` (06),
`lockProduct(Long)` (07), `adjustStockLocked(Long, int)` (09),
`transferStockLocked(Long, Long, int)` (10); задания 03–05 и 08
используют методы 01–02 (отдельных артефактов нет). Все тесты —
`@SpringBootTest` и НЕ транзакционные: конкурентные участники —
`TransactionTemplate` (автоконфигурированный `PlatformTransactionManager`)
и отдельные потоки, состояние БД — native-SELECT. Ловушки проверены
эмпирически: без `@Lock` (01–02), обычный `findById` вместо блокировки
(03, 05), `reserveStock` без блокировки (06 — перепродажа/конфликт
версий), `lockProduct` без блокировки (07 — нет жертвы deadlock),
`adjustStockLocked` без блокировки (09 — сценарий B повторяет наивный),
порядок блокировок «отсюда-туда» от аргументов (10 — deadlock
`CannotAcquireLockException`). Важные факты стека (проверены
экспериментально): диалект H2 в Hibernate 6.4 генерирует
`SELECT ... FOR UPDATE` и для `PESSIMISTIC_WRITE`, и для
`PESSIMISTIC_READ` (у H2 нет `FOR SHARE`) — два `PESSIMISTIC_READ`
одной строки блокируют друг друга (08); `@Lock` Spring Data 3.2 не
имеет параметра таймаута, H2 не генерирует `NOWAIT`/`WAIT`
(`Dialect.supportsNoWait() = false`) — таймаут блокировки даёт сама H2:
DEFAULT_LOCK_TIMEOUT ~2 c суммарно (строка ~1 c + таблица ~1 c),
SQLState `HYT00`, code `50200`, «Timeout trying to lock table»; после
50200 HikariCP помечает соединение сломанным, откат не удаётся, на
границе Spring — `JpaSystemException: Unable to rollback against JDBC
Connection` (04); deadlock в H2 — SQLState `40001`, жертву (любую из
транзакций) выбирает H2, на границе Spring —
`CannotAcquireLockException`, соединение не ломается (07, 10);
блокировки строковые — другая строка не блокируется (05). `@Version`
не является средством решения: задание 09 показывает контраст — наивный
конкурентный апдейт падает на версии (`ObjectOptimisticLockingFailureException`,
потерянное приращение), заблокированный — сериализован (оба приращения
записаны).

### 21. First-level cache (10)
Студенческий артефакт: `@Service com.example.jpalab.service.ProductCacheService`
(стартового кода в репо нет — создаёт студент: `@Service` +
`@PersistenceContext EntityManager`, 10 публичных `@Transactional`
методов, REQUIRED — присоединяются к транзакции теста):
`loadProductTwice(Long)` (01 — два find по id, одна инстанция, 1 SQL);
`loadManagedById(Long)` (02 — managed-загрузка по id); `changePriceInContext(Long, BigDecimal)`
(03 — dirty-сущность живёт в PC: из PC новое значение без SQL,
из другого соединения до commit — старое); `reloadAfterClear(Long)`
(04 — find → clear → find, 2 SELECT, новая инстанция);
`reloadAfterDetach(Long)` (05 — find → detach → изменение
detached → find, изменение теряется); `refreshAfterChange(Long)`
(06 — find → изменение → refresh, изменение отброшено, UPDATE нет);
`rereadInSameContext(Long)` (07 — find; «долгая» транзакция и
внешний коммит строит тест: повторный find — 0 SQL и stale-значение);
`clearAndReload(Long)` (08 — clear → find, видит внешний commit,
новая инстанция, 1 SELECT; накопительное: сетап через метод 07);
`flushKeepsEntityManaged(Long, BigDecimal)` (09 — find → изменение →
flush → find: 1 SELECT + 1 UPDATE, сущность остаётся managed);
`readSharedCategoryName(Long, Long)` (10 — два товара одной LAZY-
категории: 3 SELECT, одна инстанция категории). Все тесты —
`@SpringBootTest` и НЕ транзакционные: реальная транзакция — через
`TransactionTemplate`, количество SQL — Hibernate Statistics
(`em.unwrap(Session.class).getSessionFactory().getStatistics()`,
`getPrepareStatementCount()`, `clear()` перед окном замера);
«внешний commit» — JdbcTemplate на отдельном autocommit-соединении
пула (JDBC не проходит через Hibernate и в статистику не попадает).
Ловушки проверены эмпирически: JPQL-запрос вместо find (01 — 2 SQL);
clear внутри метода (02 — повторный find в тесте читает заново);
clear после изменения (03 — инстанция не в PC, `isSameAs` падает);
без clear (04 — 1 SELECT); мутация managed-сущности вместо detach
(05 — изменение записывается, цена не исходная); без refresh (06 —
вернуто изменённое значение, UPDATE закоммичен); clear внутри метода
(07 — новая инстанция с новым значением вместо stale-кэша); без clear
(08 — stale-инстанция и 0 SQL); без flush (09 — 1 SQL в окне);
flush + clear + reload (09 — 3 SQL вместо 2). Важные факты стека
(проверены экспериментально): короткозамыкание по identity map даёт
ТОЛЬКО загрузка по id (`em.find` / `Session.get` / `findById`);
JPQL- и native-запросы сущность всегда выполняют реальный SELECT, но
маппят строку на инстанцию из PC (одна ссылка на все формы загрузки,
02); dirty-изменение до commit не видно из другого соединения
(H2 READ COMMITTED), но видно из любого «чтения» того же PC без SQL
(03); `em.flush()` записывает UPDATE, но НЕ сбрасывает PC (09);
`em.refresh()` перезаписывает поля из БД и отбрасывает dirty-
состояние (06); общая LAZY-ассоциация инициализируется одним
SELECT'ом, у двух сущностей это одна инстанция (10).

### 22. Second-level cache (10)
Студенческий артефакт: `@Cache(usage = ...)`-аннотации на `Book`
(сущность — задачи 01–04, 07–10; поле `genres` — с задачи 05; смена
strategies на `TRANSACTIONAL` — задача 08) + `@Service
com.example.jpalab.service.BookCacheService` (стартового кода в репо
нет — создаёт студент: `@Service` + `@PersistenceContext EntityManager`,
9 публичных `@Transactional`-методов): `findById(Long)` (01);
`updatePrice(Long, BigDecimal)` (02 — UPDATE перезаписывает запись SLC
«на месте»: следующий find 0 SQL с новым значением); `deleteBook(Long)`
(03 — DELETE удаляет запись: следующий find 1 SELECT, null);
`isBookCached(Long)` (04 — внешний JDBC-UPDATE не виден: 0 SQL со
старым значением, запись в регионе); `genresOf(Long)` (05 — `@Cache`
на коллекции: первый доступ 2 SQL, повторный 0 SQL);
`addGenre(Long, String)` (06 — изменение коллекции инвалидирует запись:
перечитывание 1 SQL с новым содержимым); `evictBook(Long)`
(07 — evict одной записи: следующий find 1 SQL, ещё следующий 0 SQL);
задача 08 без нового метода — смена `usage` на `TRANSACTIONAL`,
проверка через `EntityPersister` → `getCacheAccessStrategy()
.getAccessType()`; `evictAllBookEntries()` (09 — evict всего региона:
containsEntity=false, перечитывание 2 книг — 2 промаха региона);
`resetToDatabaseState(Long)` (10 — evict + find: устаревшее значение
после внешнего JDBC-UPDATE, перечитывание актуального, повторный hit).
Все тесты — `@SpringBootTest` и НЕ транзакционные: реальная транзакция —
через `TransactionTemplate`, количество SQL — Hibernate Statistics,
регионы — `getSecondLevelCacheRegionNames()` /
`getCacheRegionStatistics(name)` (put/hit/miss); «внешний commit» —
JdbcTemplate (JDBC не проходит через Hibernate и в статистику не
попадает). Ловушки проверены эмпирически: без `@Cache` на сущности
(01 — 2 SELECT), UPDATE без перезаписи записи (02 — stale-цена),
без инвалидации при DELETE (03 — find без SQL вместо 1), без `@Cache`
на коллекции (05 — 1 SELECT вместо 0 во второй транзакции),
READ_WRITE вместо TRANSACTIONAL (08 — AccessType), evict без id (09 —
нечто выгружается). Важные факты стека (проверены экспериментально):
в Hibernate 6.4 аннотаций `@Cacheable`/`@CollectionCache` НЕТ — есть
`@org.hibernate.annotations.Cache(usage = ...)`, `usage` по умолчанию
`NONE` (голый `@Cache` кэш НЕ включает); провайдер — JCache + Caffeine
(pom: `hibernate-jcache` + `caffeine:jcache`); запись сущности не
кладётся при INSERT (первый find — 1 SQL), кладётся при LOAD;
`jakarta.persistence.Cache` (JPA 3.1) минимален (contains/evict/unwrap) —
статистику регионов берут из `org.hibernate.stat.Statistics`; метаданные
кэша — `(SessionFactoryImplementor) sf → getRuntimeMetamodels() →
getMappingMetamodel().getEntityDescriptor(имя) → hasCache() / 
getCacheAccessStrategy().getAccessType()`.

### 23. N+1: обнаружение и решения (10)
Студенческие артефакты: `CategoryRepository#findAllWithProductsJoined`
(02 — @Query left join fetch, 5 -> 1 SQL, пустая категория остаётся) +
`findByNameStartingWith(String)` (03 — derived + `@EntityGraph(
"products")`, предикт и граф одним запросом) +
`findAllCategoryProductPairs` (09 — плоская open interface проекция
`dto.CategoryProductPair`, 1 запрос, 4 строки, null-товар у пустой
категории); `ProductRepository#findAllWithCategoryLoaded` (05 —
@ManyToOne, товар с null-категорией не теряется) +
`findAllWithProductTagsLoaded` (06 — M2M владельская сторона, без
дублей сущностей) + `findAllWithTagsLoaded` (07 — @ElementCollection);
`ProductService#categoryProductsReport` (01 — наивный отчёт
1 + 4 = 5, пустая коллекция тоже стоит SELECT) +
`categoryLoadingComparison` (04 — record `dto.CategoryFetchComparison`,
2 SQL, данные от обоих способов равны) +
`pageCategoriesWithProducts(Pageable)` (10 — двухшаговая пагинация:
count + id страницы + fetch join по id = 3 SQL на страницу);
`ProductTagService#allTagProductNames` (08 — наивный цикл по
`Tag.products`) + `@BatchSize(size = 2)` на поле `Tag.products`
(5 коллекций -> 1 + 3 IN-батча = 4 SQL вместо 6). Все тесты —
`@DataJpaTest` (данные создаёт тест, rollback; замер —
`Statistics.clear()` + `getPrepareStatementCount()` + `em.clear()`
между фазами); задания 05–07 объединяют обнаружение (наивная фаза —
в самом тесте) и лечение (метод студента); задание 10 сначала
показывает ловушку без кода студента: count-запрос через join считает
joined-строки (2 + 2 + 1 = 5 вместо 3 категорий), а Hibernate 6.4
ограничивает fetch join по УНИКАЛЬНЫМ сущностям (содержимое
страницы корректно, ломаются метаданные Page). Факты, проверенные
экспериментально: `@BatchSize` — это Hibernate-аннотация
`org.hibernate.annotations.BatchSize`, в 6.4 атрибут `size` (НЕ
`batchSize`), работает на M2M owner/mappedBy и @ElementCollection;
@EntityGraph на to-one в H6.4 строится как LEFT JOIN (null не
теряется); пустая LAZY-коллекция стоит отдельного SELECT; derived-
условие `SizeGreaterThan` по коллекции Spring Data НЕ поддерживает;
Lombok-процессор проекта вырезает `recordValues()` из скомпилированных
records — тест задания 04 читает DTO-аксессоры рефлексивно.

### 24. Collections: LAZY, initialization and modification (10)
Студенческие артефакты: `@Service com.example.jpalab.service.CollectionBehaviorService`
(стартового кода в репо нет — создаёт студент: `@Service` +
`@PersistenceContext EntityManager` + `TransactionTemplate`; задания
накопительные: новый метод в каждом задании):
`lazyLoadPhases(Long)` (01 — record `dto.LazyLoadPhases(1, 2, 2)`: загрузка
категории — 1 SQL без коллекции, первое обращение — +1 SELECT);
`touchCollectionTwice(Long)` (02 — 2 SQL: повторное обращение к
инициализированной коллекции без SQL);
`accessAfterTransaction(Long)` (03 — обращение после конца транзакции —
`LazyInitializationException`, метод возвращает simple name);
`categoriesWithProductsFetched(String)` (04 — left join fetch: 1 SQL,
пустая категория остаётся в результате (LEFT-семантика), доступ к
коллекциям возвращённых detached-сущностей вне транзакции безопасен);
`CategoryRepository#findByNameContaining(String)` (05 — derived +
`@EntityGraph("products")`: предикат и граф одним запросом, 1 SQL);
`compareNaiveAndFixed(String)` (06 — record `dto.TraversalReport(5, 1,
fixedCategories)`: наивный обход 1 + 4 = 5 (пустая коллекция тоже
стоит SELECT) против исправленного 1);
`addProductToCategory(Long, String)` (07 — 2 SQL: чистое добавление в
неинициализированную LAZY-коллекцию в Hibernate 6.4 коллекцию не грузит
— SELECT категории + INSERT с FK);
`removeProductFromCategory(Long, Long)` (08 — 6 SQL: SELECT категории +
SELECT коллекции + 3 DELETE вспомогательных строк
(`product_attributes`, `product_tag_link`, `product_tags`) + DELETE
самого товарa; `orphanRemoval = true`);
`mergeDetachedAndRecover(Long)` (09 — record
`dto.MergeRecoveryReport("LazyInitializationException", 1, 0, 2)`: загрузка
при merge в Hibernate 6.4 — один SELECT с left join на коллекцию —
после merge коллекция уже загружена);
`modifyDetachedCollection(Long, String)` (10 — record
`dto.DetachedModificationReport(0, 3, 2)`: изменение коллекции
detached-сущности — 0 SQL в транзакции модификации, в памяти +1
элемент, в БД изменений нет).
Все тесты — `@SpringBootTest`, не-транзакционные: сценарные транзакции —
`TransactionTemplate` сервиса (реальные границы сессий: «после
транзакции» — действительно после транзакции), сев/очистка теста —
`TransactionTemplate`, SQL — Hibernate Statistics
(`getPrepareStatementCount()` + `clear()` перед окном замера), итоговое
состояние БД — native-SELECT (мимо L1-кэша). Факты, проверенные
экспериментально: `jakarta.persistence.PersistenceCollection`/
`isInitialized()` НЕТ в JPA 3.1 API — «загружена ли коллекция»
проверяется поведением (дельта счётчика SQL + доступ к detached-
сущности вне транзакции: LIE или тишина); `em.merge` detached-
сущности с LAZY-коллекцией в Hibernate 6.4 грузит управляемый экземпляр
одним SELECT с left join на коллекцию (обращение после merge — 0 SQL);
чистое добавление в неинициализированную LAZY-коллекцию — без
загрузки (2 SQL, а не 3); orphanRemoval-удаление Product — 3
дополнительных DELETE вспомогательных таблиц (2 × `@ElementCollection` +
M2M-связка) перед DELETE самой строки (всего 6 SQL).

### 25. Flush и ActionQueue (10)
Студенческий артефакт: `@Service com.example.jpalab.service.ActionQueueService`
(стартового кода в репо нет — создаёт студент: `@Service` с именем бина
`actionQueueService` + `@PersistenceContext EntityManager` +
`TransactionTemplate`; задания накопительные: новый метод в каждом
задании). Связь `Category 1—N Product` (`cascade = ALL`,
`orphanRemoval = true`, контейнер `List`); все методы — в одной
транзакции (`TransactionTemplate`), чтобы flush/commit были реальными.
Методы: `createCategoryWithProduct(String, String)` (01 — INSERT
категории раньше INSERT товара, FK в БД); `changeManagedPrice(Long,
BigDecimal)` (02 — dirty-изменение без `save()`: ровно один UPDATE
`products` на flush); `persistFlushAndCount(Long, String)` (03 —
persist + явный `em.flush()` + JPQL-count: INSERT в SQL-логе раньше
COUNT, счётчик == 1); `deleteProductById(Long)` (04 — `em.remove` +
flush: один DELETE `products`, auxiliary-DELETE по `product_tags`
раньше него); `mixedActions(String, Long, BigDecimal, Long)` (05 —
persist + dirty + remove в одной транзакции: порядок групп
INSERT → UPDATE → DELETE); `addProductToCategory(String, String)` (06
— новый товар в существующей категории: один INSERT с FK сразу,
UPDATE нет); `moveProductToCategory(Long, String)` (07 — перенос:
ровно один UPDATE FK, без delete/insert; из старой коллекции НЕ
вынимать — orphanRemoval); `removeProductFromCategory(Long, Long)`
(08 — orphanRemoval: вынутый «взрослый» товар физически удаляется,
auxiliary-DELETE раньше DELETE строки); `saveCategoryWithNewProduct(
String, String)` (09 — один `em.persist` родителя, cascade: INSERT
родителя раньше INSERT товара); `removeCategoryCascade(Long)` (10 —
`em.remove` категории с двумя товарами: все DELETE товаров раньше
DELETE категории, иначе FK висящая). Все тесты — `@SpringBootTest`,
не-транзакционные: SQL-выражения и их порядок — `SqlCapture`
(`StatementInspector`, зарегистрирован в `application.properties`),
относительный порядок/число DML — помощник `SqlOrderSupport`
(`src/test`), состояние БД — native-SELECT; точный текст SQL не
проверяется. Факты, проверенные экспериментально (Hibernate 6.4.4/H2):
перехват через `StatementInspector` работает ПО ВЫПОЛНЕНИЮ
(prepared statement создаётся при каждом вызове, повторы не
скрываются); удаление Product всегда тянет 3 auxiliary-DELETE
(`product_attributes`, `product_tag_link`, `product_tags`), выполняемые
раньше DELETE самой строки; IDENTITY-ключи делают INSERT неотложным
при persist; однакостороннее добавление в inverse-коллекцию
(`c.getProducts().add(p)` без `p.setCategory(c)`) связь НЕ создаёт
(FK остаётся null); чистое добавление нового товара в LAZY-коллекцию
существующей категории — 2 SQL (SELECT категории + INSERT с FK);
упорядоченные группы ActionQueue: orphan-removal → INSERT → UPDATE →
CollectionRemove/Update/Recreate → DELETE.

### 26. JDBC batching и saveAll() (10)
Студенческий артефакт: `@Service com.example.jpalab.service.JdbcBatchingService`
(стартового кода в репо нет — создаёт студент: `@Service` с именем бина
`jdbcBatchingService` + `@PersistenceContext EntityManager` +
репозитории `StockMove`/`StockMoveIdentity`/`StockNote`/`Product` +
`TransactionTemplate`; задания накопительные: новый метод в каждом
задании). Инфраструктурные сущности темы (в стартовом коде, без
решений): `StockMove` (SEQUENCE `stock_move_seq`, allocationSize 50,
`@BatchSize(size = 10)`, таблица `stock_moves`), `StockMoveIdentity`
(IDENTITY + `@BatchSize(size = 10)`, таблица `stock_moves_identity`),
`StockNote` (SEQUENCE, таблица `stock_notes`) + репозитории.
Методы: `saveMoves(int)` (01 — базовая линия: 20 INSERT = 20
SQL-выражений, батчинг выключен); `insertSqlReport(int)` (02 —
batch_size=10: 30 INSERT = 1 SQL-выражение, логических вставок в
статистике 30; отчёт rows/insertStatements/logicalInserts);
`saveIdentityMoves(int)` (03 — IDENTITY не батчится: 20 INSERT = 20
выражений даже при batch_size=10); `bumpMoves(String)` (04 —
dirty-UPDATE managed батчатся: 20 UPDATE = 1 SQL);
`bumpVersionedProducts(int)` (05 — @Version НЕ отменяет батчинг UPDATE
в Hibernate 6: 20 версионных UPDATE = 1 SQL, version 0→1);
`saveInterleaved(int)` (06 — order_inserts=true: чередуемые persist
двух сущностей в SQL превращаются в два цельных блока INSERT);
`bumpAllInterleaved(int)` (07 — order_updates=true: аналог для
UPDATE); `countInsertBatches(int, int)` (08 — собственный
SessionFactory + собственный ConnectionProvider-прокси: счётчик
executeBatch, 25 INSERT при batch_size=10 = 3 батча);
`updateBatchesReport(int, int)` (09 — insertBatches + updateBatches +
logicalUpdates из статистики); `identityVsSequenceReport(int, int)`
(10 — в одной фабрике: SEQUENCE-вставки в ceil(n/10) executeBatch,
IDENTITY-вставки — ни одного executeBatch). Все тесты —
`@SpringBootTest`, не-транзакционные: сценарные транзакции —
`TransactionTemplate` внутри метода студента; число SQL-выражений —
`SqlCapture` + помощник `BatchingSupport` (`src/test`: `count` и
`transitions`), состояние БД — репозиторий/native; JDBC-батчи —
отчёт студента (собственный прокси, `org.hibernate.engine.jdbc.connections.spi.ConnectionProvider`).
Глобального `hibernate.jdbc.batch_size` в `application.properties`
НЕТ (базовая линия — без батчинга); контексты с `batch_size=10`,
`order_inserts=true`, `order_updates=true` создаются свойствами
самих тестов. Факты, проверенные экспериментально (Hibernate 6.4.4/H2):
`@BatchSize` без глобального `jdbc.batch_size` не действует;
IDENTITY-INSERT немедленный (батчится никогда); версионные UPDATE
в Hibernate 6 батчатся по умолчанию; перехват `StatementInspector`
идёт ПО ВЫПОЛНЕНИЮ — один executed prepared statement (батч из N
строк) = ОДНО выражение в `statements()`; DDL `create-drop` идёт
через `Statement`, `select next value for ...` — через
`executeQuery` — оба не трогают счётчик executeBatch.

### 27. Soft delete (10)
Студенческий артефакт: `@Service com.example.jpalab.service.SoftDeleteService`
(стартового кода в репо нет — создаёт студент: `@Service` с именем бина
`softDeleteService` + `@PersistenceContext EntityManager` +
`MemoRepository` + `TransactionTemplate`; задания накопительные: новый
метод в каждом задании) + аннотации `@SQLDelete`/`@Where` на сущности
`Memo` (задание 01). Инфраструктурная сущность (стартовый код, без
решений): `Memo` (таблица `memos`: `id` (IDENTITY), `title` (`unique`),
`body`, `deleted` — БЕЗ soft-delete аннотаций; фабрика `Memo(title, body)`)
и `MemoRepository` (`findByTitleContaining`, `findByTitleStartingWith`).
Методы: `softDeleteReport(long)` (01 — строка остаётся в БД с
deleted=true, `findById` её не видит);
`softDeleteById(long)` (02 — в перехваченном SQL ровно одно
`UPDATE memos` и ноль `DELETE FROM memos`);
`visibilityReport(String)` (03 — `@Where` прячет удалённые из
связанного поиска и JPQL, но не из native: 2/2/3);
`restoreReport(long)` (04 — восстановление native-UPDATE
`deleted = false`: та же запись снова видна с теми же id/данными);
`sameTxVisibilityReport(long)` (05 — мёртв для persistence context,
жив в БД: повторный find в той же транзакции — null, строка в БД);
`titleReuseReport(String)` (06 — unique-title, занятый удалённой
строкой, занять нельзя: persist+flush → нарушение ограничения,
откат);
`detachedRemoveReport(long)` (07 — `em.remove` detached-копии бросает
`IllegalArgumentException`, физическая строка цела);
`bulkSoftDeleteByTitlePrefix(String)` (08 — «массовое» логическое
удаление 5 записей = 5 сущностных UPDATE, а не bulk-DELETE);
`hardDeleteReport(String)` (09 — единственный физический native DELETE
освобождает unique-title);
`softDeleteRiskReport(int)` (10 — сводный риск-отчёт по семейству
записей: создание, логические удаления, блокировка title,
«исчезновение» из PC, физический DELETE, отсчёт). Все тесты —
`@SpringBootTest`, не-транзакционные: сценарные транзакции —
`TransactionTemplate` внутри методов студента, состояние БД —
native-SELECT/JdbcTemplate (мимо L1-кэша), форма SQL — `SqlCapture`
(задания 02, 08). Границы: без Auditing/@Version (тема 12), без bulk
`@Modifying` (тема 09 — «массовое» удаление здесь именно через цикл
`em.remove`), без `@ElementCollection` (тема 15) и `@ManyToMany`
(тема 16). Факты, проверенные экспериментально (Hibernate 6.4.4/H2):
`em.remove` detached-инстанции бросает `java.lang.IllegalArgumentException`
(JPA-семантика, а не `TransientObjectException`); после `em.remove` в
той же транзакции повторный `find` немедленно возвращает null (запись
«забыта» persistence context'ом до commit); `@Where` подставляется в
связанные поиск-методы, JPQL (включая count) и `em.find`, но не
действует в native-запросах — они видят все физические строки.

## Проверено командой

```bash
cd D:/study/SQLTrain/jpa-lab
bash verify-links.sh     # 270 ссылок, ошибок 0
mvn test                 # Tests run: 270, Failures: 267, Errors: 3, Skipped: 0
```

(3 ожидаемых error — базовая линия тем 17/18: нет таблицы `products_base`
(задания 17.03/17.04) и нет колонки `BASE_AMOUNT` (задание 18.02);
ещё 10 failures из 267 — базовая красная линия темы 27: нет бина
`softDeleteService`.)

## План (только по явным запросам)

Темы 28–32, по 10 заданий каждая, те же правила (10 тестов заранее,
красный до / зелёный после, формат TASK-XX.md):

28. Querydsl
29. Продвинутые транзакции: уровни изоляции, long-running
30. Query cache
31. Hibernate Event Listeners
32. Полный маппинг коллекций
