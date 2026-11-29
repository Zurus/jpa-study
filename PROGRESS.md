# PROGRESS — jpa-lab

> Рабочее состояние проекта. Последнее обновление — после создания темы 23
> (23-n-plus-one-solutions) по явному запросу.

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

## Состояние (после аудита и создания тем 13–23)

- Текущий охват: 23 темы (01–23), по 10 заданий = 230 заданий и 230
  заранее созданных unit-тестов; пакеты тестов `com.example.jpalab.tasks.t01`…`t23`.
- Тестовые классы: `src/test/java/com/example/jpalab/tasks/<тема>/TASK01Test.java`…`TASK10Test.java`;
  пакеты Java `com.example.jpalab.tasks.t01`…`t23`.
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
  сервисы-заготовки
  (`ProductService`, `ProductLifecycleService`, `ProductVersioningService`,
  `ProductCriteriaService`, `ProductElementCollectionService`,
  `ProductTagService`, `ProductHierarchyService`, `OfferService`).
- Стартовые методы в репозиториях, раскрывающие решения, удалены
  (в т.ч. «примерные» методы и 14 legacy-тестов, их использующих).
- Все 230 тестов отрабатывают модель «красный до / зелёный после»:
  в базовом состоянии все 230 красные («Задание не реализовано»);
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
  230 тестов, 217F/3E — ровно базовая линия, регрессий нет.
- Все `tasks/*/README.md` и `TASK-XX.md` в одном формате: стартовый код,
  точная команда `mvn -Dtest=<класс>#<метод>`, критерий приёмки,
  подсказка без решения.
- `verify-links.sh` проверяет все 230 ссылок на тесты: ошибок 0.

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
@Where/@SQLRestriction, @SQLDelete (без мягкого удаления — тема 27).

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

## Проверено командой

```bash
cd D:/study/SQLTrain/jpa-lab
bash verify-links.sh     # 230 ссылок, ошибок 0
mvn test                 # Tests run: 230, Failures: 227, Errors: 3, Skipped: 0
```

(3 ожидаемых error — базовая линия тем 17/18: нет таблицы `products_base`
(задания 17.03/17.04) и нет колонки `BASE_AMOUNT` (задание 18.02).)

## План (только по явным запросам)

Темы 24–30, по 10 заданий каждая, те же правила (10 тестов заранее,
красный до / зелёный после, формат TASK-XX.md):

24. Querydsl
25. Продвинутые транзакции: уровни изоляции, long-running
26. Query cache
27. Hibernate Event Listeners
28. Soft delete
29. Производительность (базовые формы N+1 и их лечение — тема 23)
30. Полный маппинг коллекций
