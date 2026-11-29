# JPA Lab — спецификация

Практическая часть курса JavaRush «SQL & Hibernate»: Spring Data JPA / Hibernate.

## Технологии
- Java 17
- Spring Boot 3.2
- Maven
- Spring Data JPA + Hibernate 6
- H2 (in-memory, READ COMMITTED)
- Lombok
- JUnit 5
- AssertJ
- Hibernate Statistics (подсчёт SQL-запросов в тестах)
- Second-level cache: JCache + in-memory провайдер Caffeine (тема 22)
- spring-boot-starter-validation (Bean Validation)

## Сущности (стартовый код, не менять структуру)
- `Product`: id (IDENTITY), name, price, stockQuantity, createdAt, updatedAt, version (`@Version`), category (`@ManyToOne @JoinColumn @Lazy`), tags (`Set<String>`, `@ElementCollection`, таблица `product_tags`), attributes (`Map<String, String>`, `@ElementCollection` + `@MapKeyColumn`, таблица `product_attributes`) — тема 15, productTags (`Set<Tag>`, владелец `@ManyToMany` + `@JoinTable(name = "product_tag_link")`) — тема 16
- `Category`: id, name, products (`@OneToMany(mappedBy = "category", cascade = ALL, orphanRemoval = true)`)
- `Order`: id, orderDate, product (`@ManyToOne`)
- `Tag` (тема 16, таблица `tags`): id, name, products (`Set<Product>`, `@ManyToMany(mappedBy = "productTags")`)
- `Money` (тема 18, `@Embeddable`): amount (`BigDecimal`), currency (`String`) — колонки по умолчанию `amount`/`currency`
- `ProductStatus` (тема 18, enum): ACTIVE/INACTIVE/DISCONTINUED; `DiscountType` (тема 18, enum): PERCENT/FIXED
- `Offer` (тема 18, таблица `offer`): id (IDENTITY), name, basePrice (`@Embedded Money` — в стартовом коде без переопределения колонок), status (`@Enumerated(EnumType.STRING)` ProductStatus), discountType (без аннотаций маппинга); у `Product` добавлено поле `status: ProductStatus` (`@Enumerated(EnumType.STRING)`)
- `BaseEntity` (тема 17, `@MappedSuperclass` в стартовом коде): id (IDENTITY), createdAt — общий корень иерархии «товары» (в заданиях 03–06 студент переводит его в `@Entity`-корень SINGLE_TABLE, таблица `products_base`, дискриминатор `ptype`)
- `DigitalProduct` (тема 17, наследует `BaseEntity`): downloadUrl
- `PhysicalProduct` (тема 17, наследует `BaseEntity`): weight (`Double`)
- `Book` (тема 22, таблица `books`): id (IDENTITY), title, price (`BigDecimal`), genres (`Set<String>`, LAZY `@ElementCollection`, таблица `book_genres`) — в стартовом коде без `@Cache` (добавляются заданиями темы 22); `BookRepository` — пустой `JpaRepository<Book, Long>`
- DTO: `ProductSummary` (open interface в `ProductRepository`), `ProductNamePrice` (record), `ProductDto` (класс с конструктором)

## Принцип обучения
Модель «красный до реализации — зелёный после»:
1. Каждое задание проверяется **заранее созданным** фиксированным unit-тестом (один тестовый класс на задание, имя `TASK<XX>Test`).
2. Студент реализует решение в `src/main/java` (репозитории / сервисы / сущности / DTO) — строго по «Что нужно сделать» и сигнатурам из `TASK-XX.md`.
3. До реализации тест **красный** (отсутствие метода студента → `AssertionError` «Задание не реализовано» через `TaskTestSupport.invoke`, либо провал поведенческой assertion).
4. После корректной реализации тест **зелёный**. Зелёный тест на базовой линии (без кода студента) — дефект задания.
5. Тест создаётся ДО студента и не меняется под решение студента.

## Правила тестов
- Репозитории и JPQL/native-запросы: `@DataJpaTest`.
- Commit/rollback, жизненный цикл, identity map, `@Version`-гонки, bulk в реальной транзакции: `@SpringBootTest` + `TransactionTemplate` (реальные транзакции, H2 READ COMMITTED).
- Сервисные контракты: `@Service` с фиксированным именем бина; тест берёт бин через `applicationContext.getBean("...")` и вызывает метод рефлексивно (`TaskTestSupport.invoke`) — модуль компилируется до реализации, отсутствие метода даёт красный тест с понятным сообщением.
- Для тем про `@Service` в `@DataJpaTest`-тестах — `@Import(Служба.class)`.
- AssertJ для всех assertions; свои минимальные данные в каждом тесте (без общих фикстур); реальное состояние БД — через native-SELECT (мимо L1-кэша).
- N+1 / пагинация: точный подсчёт prepared statements через Hibernate Statistics (`getPrepareStatementCount`, `clear()` перед замером).
- `@Modifying`: проверка изменения данных, состояния PC (clearAutomatically/flushAutomatically) и числа затронутых строк.
- `@Version`: `OptimisticLockingFailureException` при конкурентном обновлении через `productRepository.save` (граница Spring Data); JPA `OptimisticLockException` — через `em.merge`.
- **Тесты не раскрывают решение**: в тесте и в `TASK-XX.md` нет текста готового запроса/реализации; «Стартовый код» — `// TODO` + требуемая сигнатура; «Подсказка» — одна строка без готового выражения.
- Структура тестов: каталоги `src/test/java/com/example/jpalab/tasks/<NN>-<тема>/`, пакеты `com.example.jpalab.tasks.t01`…`t22`. Каталог соответствует теме, пакет — теме; сверка задания с тестом идёт по каталогу темы (имя класса `TASK01Test` совпадает во всех темах).
- Общий помощник: `TaskTestSupport.invoke(repository|service, methodName, Class<?>[] parameterTypes, Object... args)` — рефлексивный вызов метода студента; нет метода → `AssertionError` «Задание не реализовано: …». `TaskTestSupport.newInstance(className)` — рефлексивное создание класса-артефакта студента по FQCN (тема 13: `ProductSpecifications`, тема 17: классы иерархий `vehicle`/`document`); нет класса → `AssertionError` «Задание не реализовано».
- `answers/` не создаётся; решений в `tasks/`, `src/`, тестах нет.

## Формат TASK-XX.md
```markdown
# Задание XX. <название>
- Тема: <тема>
- Difficulty: <1–10>
- Что нужно сделать: <1–3 конкретных предложения: где, какой метод, какое поведение>
- Стартовый код:
```java
// TODO: <что делать>
<сигнатура метода>
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.tNN.TASKXXTest#<имя метода теста>
```
- Критерий приёмки: <тест + поведение (SQL-лог/исключения, где требуется)>
- Подсказка (не решение): <одна строка>
```

## Правила генерации
- На каждую тему ровно 10 заданий (TASK-01.md … TASK-10.md).
- Каждому заданию — ровно один заранее созданный тестовый класс `TASKXXTest` (один `@Test`-метод).
- Difficulty 1–10, строго возрастает внутри темы: 1–3 — минимальное использование конструкции; 4–7 — комбинации; 8–10 — NULL, LAZY, N+1, кэш, транзакции, граничные случаи.
- Задания не дублируются внутри темы и между темами (см. «Границы тем»).
- Тест зелёный до реализации — запрещён: задание обязано требовать артефакт студента (метод репозитория/сервиса/сущности/DTO).
- Тест самодостаточен: создаёт данные, вызывает целевой метод студента, проверяет результат и (где требуется) SQL-лог.
- `answers/` не создаётся, markdown-решения не пишутся.

## Темы: текущий скоуп (01–23, 10 заданий каждая)

### 01. Derived queries (вывод запроса из имени метода)
Предикаты (GreaterThan, Between, Containing, IgnoreCase, IsNull/IsNotNull), коннекторы And/Or, Top/First/Last, OrderBy, Sort, свойство-путь через ассоциацию (`CategoryName`), Pageable, NULL, N+1 у derived + LAZY, порядок параметров. Только имена методов — без `@Query`.

### 02. JPQL @Query
Именованные параметры (`@Param`), функции (UPPER/LOWER/CONCAT), LIKE, явные JOIN, implicit-join vs explicit, подзапрос IN, выборка одного поля/`Object[]`, JPQL+Pageable, свойство сущности vs колонка БД, L1-кэш и managed-результат. Без constructor expression (это тема 10), без Specification/Criteria/Querydsl.

### 03. Native queries
`nativeQuery = true`, snake_case-имена таблиц/колонок, авто-маппинг (сущность по `*`, `Object[]`, скаляр), JOIN в SQL, JDBC-пагинация (`setFirstResult`/`setMaxResults`), ограничение: constructor expression в native не работает, NULL в native, managed-результат, LAZY-ассоциации без fetch.

### 04. GROUP BY / HAVING
COUNT/SUM/AVG/MIN/MAX, GROUP BY (включая через ассоциацию), HAVING, LEFT JOIN и пустые группы, NULL-семантика агрегатов, алиас агрегата в HAVING (ловушка), Page по сгруппированному запросу (считает группы).

### 05. @ManyToOne (Product → Category)
Владелец FK, LAZY-прокси, identity map, dirty checking (FK + поле в одном UPDATE), transient-категория без cascade, FK-ограничение БД, удаление «одного» при живых ссылках, merge detached со сменой категории, rollback FK. Методы-артефакты — в `ProductLifecycleService`.

### 06. @OneToMany (Category → products)
Каскад PERSIST/MERGE коллекции, managed-коллекция, orphanRemoval, перенос между категориями, коллекция без обратной ссылки (FK не двигается), stale-коллекция + refresh, каскад REMOVE (дети → родитель), «двойное владение», N INSERT без батчинга, rollback каскадных INSERT-ов. Методы-артефакты — в `ProductLifecycleService`.

### 07. N+1 и стратегии загрузки (JOIN FETCH / @EntityGraph / batch fetching)
Измерение 1+N через Hibernate Statistics, JOIN FETCH (to-one и с WHERE/ORDER BY), @EntityGraph, batch fetching (`default_batch_fetch_size`), fetch join + пагинация, «мультипликация» строк в count-запросе, сервисный сценарий. L1-кэш здесь — только контекст, отдельной темой кэширования не является.

### 08. Пагинация (Page / Slice / Pageable / Sort)
Page (count + данные, 2 SQL) vs Slice (hasNext, «лишняя» строка, 1 SQL), метаданные Page, PageRequest («за концом», size=0), Sort и тай-брейки по уникальному ключу, пагинация + фильтрация + сортировка, N+1 на странице и лечение @EntityGraph. Чистая фильтрация без Pageable — не тема 08 (это 01–04).

### 09. @Modifying
Bulk UPDATE/DELETE через `@Query`, число затронутых строк, несколько SET-полей и выражения в правой части, `IN :names`, flushAutomatically, clearAutomatically, «устаревшая» сущность переписывает bulk UPDATE, bulk DELETE обходит JPA cascade (FK), оба флага в реальной транзакции. Без @Version-сценариев (это тема 12).

### 10. Проекции
Четыре формы: open interface, record (constructor expression), класс с конструктором, скалярные `Object[]`; проекции с JOIN / LEFT JOIN (null-категория), сортировка по полям JOIN, порядок аргументов конструкторного выражения, один запрос в двух формах. Новые DTO студент создаёт сам в `com.example.jpalab.dto`.

### 11. Жизненный цикл Entity
Transient/Persistent/Detached/Removed, persist vs save vs merge, dirty checking, identity map (одна транзакция — одна инстанция; разные транзакции — разные), `em.clear()`, rollback и IDENTITY-ключ. Актор — сервис `ProductLifecycleService` (каждый метод — REQUIRES_NEW); тесты `@SpringBootTest` + `TransactionTemplate`. Транзакционные свойства (уровни изоляции, savepoints, матрица propagation) — не тема 11 (плановая тема 25).

### 12. Нюансы (Bean Validation / Auditing / @Version)
Bean Validation на flush (не на setter), `@Size` на сущностях, Auditing (`@CreatedDate`/`@LastModifiedDate`, «пустой» flush не двигает поля), `@Version` (JPA-UPDATE поднимает version), оптимистичная блокировка (`OptimisticLockingFailureException` через repository.save, retry-паттерн), bulk `@Modifying` не трогает version. Без pessimistic locking `@Lock` (тема 20), без soft delete (плановая тема 28), без second-level cache (тема 22).

### 13. Specification: динамические предикаты
`Specification<Product>` и `JpaSpecificationExecutor` (добавлен в `ProductRepository` в стартовом коде): первый предикат (eq), comparison (`>=`), динамический фильтр (null — «всегда верен»), композиция `and`/`or`/`not`, `Specification.where`, переиспользуемые спецификации, предикат по свойству-пути через ассоциацию (`category.name`, implicit-join), ловушка приоритета `and`/`or` (явная группировка), полный динамический фильтр (открытый диапазон цены + категория + остаток, NULL-категория), Specification + Pageable. Артефакт — класс `com.example.jpalab.repository.ProductSpecifications` (статические методы, публичный no-arg конструктор); тесты находят класс/методы рефлексивно (`TaskTestSupport.newInstance` + `invoke`). Только Specification: без прямого Criteria API (тема 14) и Querydsl; статические фильтры — 01–04, чистая пагинация — 08 (здесь только в сочетании со Specification).

### 14. Criteria API: программные запросы
Программная сборка запроса без строкового JPQL: `CriteriaBuilder`, `CriteriaQuery<T>`, `Root`, `Path`, `Predicate`, `Join`; eq/диапазон/`in`-предикаты; выборка `Path` (скаляр `CriteriaQuery<String>`); `Join` (inner) и `JoinType.LEFT` с NULL-семантикой (товар без категории); сортировка `CriteriaQuery.orderBy` (тай-брейк при равных значениях); программная сборка динамического WHERE (условные предикаты, список имён); агрегаты `cb.sum` (NULL по пустой группе) и `cb.avg` (тип `Expression<Double>`); подзапрос `subquery` («категории с дорогим товаром»); GROUP BY + HAVING + orderBy по группе (аналог запроса темы 04 в программной форме — разрешённое исключение). Артефакт — методы сервиса `com.example.jpalab.service.ProductCriteriaService` (скелет сервиса с `EntityManager` в стартовом коде; тесты через `@Import` + `TaskTestSupport.invoke`). Только Criteria API на прямую: без Specification (тема 13) и Querydsl (тема 20); логические запросы тем 01–04 разрешено повторять в форме Criteria; чистая пагинация — тема 08.

### 15. Элементные коллекции (@ElementCollection)
Коллекции простых значений (не сущностей): `Product.tags` — `Set<String>` через `@ElementCollection` + `@CollectionTable` + `@Column`; `Product.attributes` — `Map<String, String>` через `@ElementCollection` + `@CollectionTable` + `@MapKeyColumn` + `@Column` (обе уже объявлены в стартовом коде сущности, с `@Builder.Default`). Материализация: одна строка на элемент в служебной таблице (ключ Map — отдельная колонка). Материалы: добавление/удаление одного элемента (Set-уникальность, no-op для отсутствующего), запись/удаление пары Map (замена значения), поиск по элементу Set (join, точное совпадение), поиск по паре Map (функции `KEY(a)`/`VALUE(a)` — путь `a.key`/`a.value` в Hibernate 6 недоступен), union по списку тегов (защита от пустого списка), полная синхронизация Set (diff управляемой коллекции), merge Map (сохранённые ключи не теряются), persist transient-owner с заполненными коллекциями (дефолтный каскад PERSIST). Артефакт — методы сервиса `com.example.jpalab.service.ProductElementCollectionService` (скелет с `EntityManager` в стартовом коде; тесты через `@Import` + `TaskTestSupport.invoke`, состояние БД — native-SELECT по таблицам `product_tags`/`product_attributes`). Только `@ElementCollection`: без `@OneToMany`/`@ManyToMany`, без отдельных сущностей для элементов; `@OrderColumn`/`@MapKey*` — плановая тема 30.

### 16. @ManyToMany
Связь «многие-ко-многим» `Product` ↔ `Tag` через промежуточную таблицу `product_tag_link` (обе стороны и таблица — стартовый код; имя поля-владельца `productTags`, потому что `tags` в `Product` уже занято строковой коллекцией темы 15). Владелец ассоциации и `mappedBy`; добавление/удаление связей через коллекцию владельца; двунаправленная согласованность обеих сторон в рамках одного persistence context (Hibernate не синхронизирует стороны автоматически); удаление «хвостовой» сущности Tag при cascade = NONE (связи сначала обрываются со стороны владельца; `tag.getProducts()` может быть stale — поиск через JPQL-join); поиск по имени тега (join по ассоциации); N+1 именно на коллекции `@ManyToMany` и `JOIN FETCH` (left join fetch — продукты без тегов в результате обязаны быть); «общие теги» (подзапрос/пересечение, distinct, исключение самого продукта). Артефакт — методы сервиса `com.example.jpalab.service.ProductTagService` (скелет с `EntityManager` в стартовом коде; тесты через `@Import` + `TaskTestSupport.invoke`, состояние join-таблицы — native-SELECT).

### 17. Наследование сущностей (Entity Inheritance)
Полиморфные иерархии: стартовая иерархия `BaseEntity` (`@MappedSuperclass`: `id`, `createdAt`) → `DigitalProduct` (`downloadUrl`) / `PhysicalProduct` (`weight`) плюс две создаваемые студентом иерархии — `vehicle` (`Vehicle`/`Car`/`Bus`, JOINED) и `document` (`Document`/`PdfDocument`/`OdtDocument`, TABLE_PER_CLASS). Поля `@MappedSuperclass` в подклассах; перевод иерархии на SINGLE_TABLE (`@Entity`-корень, `@Inheritance`, `@DiscriminatorColumn(name = "ptype")`, общая таблица `products_base`; `@Inheritance` на `@MappedSuperclass` в Hibernate 6 игнорируется); явные `@DiscriminatorValue`; полиморфный запрос по корню (Hibernate сам учитывает дискриминатор и материализует подкласс) и запрос по конкретному подклассу; NULL-ловушки полиморфной таблицы (колонки «чужого» типа NULL); JOINED (корневая таблица + таблицы подклассов, persist = 2 prepared statement, чтение одним join-запросом); TABLE_PER_CLASS (независимые таблицы со всеми колонками, `SEQUENCE` вместо несовместимого `IDENTITY`, полиморфный запрос = 1 UNION-запрос); сравнение стоимости persist трёх стратегий через Hibernate Statistics. Артефакт — методы сервиса `com.example.jpalab.service.ProductHierarchyService` (скелет в стартовом коде; тесты через `@Import` + `TaskTestSupport.invoke`), аннотации на стартовых сущностях и классы иерархий `com.example.jpalab.entity.vehicle.*` / `com.example.jpalab.entity.document.*` студента (тесты находят их через `TaskTestSupport.newInstance` + рефлексию). Сущность `Product` не меняется.

### 18. Embedded-типы и конвертеры
Ценностные типы и кастомный маппинг: стартовый `@Embeddable Money` (`amount` BigDecimal, `currency` String), enum `ProductStatus` (ACTIVE/INACTIVE/DISCONTINUED — поле `Product.status`, `@Enumerated(EnumType.STRING)`) и `DiscountType` (PERCENT/FIXED), сущность `Offer` (таблица `offer`: `id`, `name`, `basePrice` — `@Embedded Money` без переопределения колонок, `status` — `@Enumerated(EnumType.STRING)`, `discountType` — без аннотаций), пустой `OfferRepository`, скелет `OfferService` (`@Service` + `EntityManager`, методов нет). Задания накопительные — аннотации и поля из предыдущих заданий остаются. Сохранение Offer с вложенным типом (`saveOffer`); `@AttributeOverrides` у `basePrice` (`base_amount`/`base_currency`, дефолтные `amount`/`currency` исчезают); второй `@Embedded Money` (`discountedPrice`) со своими колонками `discount_amount`/`discount_currency` (два вложенных типа одного класса без overrides пишут в общие колонки); `@Enumerated(EnumType.ORDINAL)` для нового поля `lastKnownStatus` (номера 0/1/2 в колонке); `ProductStatusConverter` (нижний регистр) студента, явный `@Convert` только на `Offer.status` (контроль: `Product.status` остаётся `DISCONTINUED`); `DiscountTypeConverter` (PERCENT→"P", FIXED→"F") с `@Converter(autoApply = true)` — поле без аннотаций; `MoneyTextConverter` ("сумма валюта") — `Money` в одной текстовой колонке `total` через `@Convert`; вложенный `@Embeddable com.example.jpalab.entity.PriceRange` (`min`/`max` — `Money`, `@AttributeOverrides` внутри класса: `min_*`/`max_*`) + `@Embedded` в `Offer`; `@AttributeOverride` с атрибутами `@Column` (base_currency — VARCHAR(3) NOT NULL); JPQL-сумма по пути вложенного типа (`basePrice.amount` / `basePrice.currency`, пустое множество → NULL). Артефакт — методы `OfferService`, аннотации на `Offer`, конвертеры и `PriceRange`, созданные студентом (тесты находят поля/классы студента рефлексивно: `TaskTestSupport.newInstance` + сеттеры по имени, состояние БД — native-SELECT и `INFORMATION_SCHEMA`).

### 19. `@Transactional`: propagation и rollback
Транзакционные границы через Spring: атомарность по умолчанию (rollback уже записанных UPDATE при RuntimeException), `noRollbackFor` (выбранный RuntimeException не откатывает), `Propagation.REQUIRES_NEW` (собственная транзакция, вызывающая — на паузе; commit переживает rollback внешней), `Propagation.MANDATORY` (`IllegalTransactionStateException` без транзакции вызывающего, тело не выполняется), `Propagation.REQUIRED` (присоединение к транзакции вызывающего — изменение умирает вместе с ней), `rollbackFor` (checked-исключение, по умолчанию не откатывающее транзакцию), `TransactionTemplate` (программная граница: commit внутри шаблона переживает последующее исключение), `readOnly = true` (подсказка, а не guard: dirty-UPDATE managed-сущности молча не записывается без исключения, `persist` в ней работает), изолированная внутренняя граница «откат только внутренней части» через внутреннюю REQUIRES_NEW-транзакцию (NESTED в этом стеке недоступен: `JpaTransactionManager`/JpaDialect не поддерживает savepoints, Hibernate 6 не имеет `Session.savepoint`), пакет операций, где каждая операция — собственная транзакция (self-вызов через прокси). Актор — `ProductService` (добавление методов; студент создаёт исключения `com.example.jpalab.exception.PriceSyncException` (RuntimeException) и `com.example.jpalab.exception.OverstockLimitException` (checked)). Все тесты — `@SpringBootTest` и НЕ транзакционные: реальные транзакции только через `TransactionTemplate` (автоконфигурированный `PlatformTransactionManager`), состояние БД — native-SELECT. Факт стека: `Product.stockQuantity` ограничен `@PositiveOrZero` (тема 12) — отрицательный остаток записать нельзя, валидатор срабатывает на flush раньше бизнес-проверки, поэтому проверки «не уйти в минус» делаются в памяти ДО flush.

### 20. Пессимистичная блокировка
`@Lock(PESSIMISTIC_WRITE/PESSIMISTIC_READ)` в `@Query` (`ProductRepository#findByNamePessimisticWrite/#findByNamePessimisticRead`) + методы `ProductService` (`reserveStock`, `lockProduct`, `adjustStockLocked`, `transferStockLocked`): блокировки строк в реальных транзакциях (`TransactionTemplate` + потоки), lock timeout (H2: SQLState `HYT00`, HikariCP помечает соединение сломанным — `JpaSystemException` на границе Spring), deadlock (H2 SQLState `40001`, жертву выбирает H2 — `CannotAcquireLockException`), контраст с `@Version` (тема 12). Факты стека: диалект H2 в Hibernate 6.4 генерирует `SELECT ... FOR UPDATE` и для `PESSIMISTIC_READ` (у H2 нет `FOR SHARE`); `@Lock` в Spring Data 3.2 не имеет таймаута, H2 не генерирует `NOWAIT`/`WAIT` (таймаут — сам H2, `DEFAULT_LOCK_TIMEOUT` ~2 c). Студенческий артефакт — 2 метода репозитория + 4 метода сервиса; тесты `@SpringBootTest`, не транзакционные, состояние БД — native-SELECT.

### 21. First-level cache
Persistence context (identity map) в пределах одной транзакции: повторный find по id — без SQL и та же инстанция (все формы загрузки: find / JPQL / репозиторий); dirty-сущность «живёт» в PC (из PC новое значение без SQL, в БД старое до commit); `em.clear()` / `em.detach()` / `em.refresh()`; stale-значение L1 в долгой транзакции (внешний commit не виден без clear); flush ≠ clear; общая LAZY-ассоциация двух товаров — один SELECT, одна инстанция. Студенческий артефакт: `@Service ProductCacheService` (создаёт студент, 10 `@Transactional`-методов); тесты `@SpringBootTest`, не транзакционные, SQL — Hibernate Statistics, «внешний commit» — JdbcTemplate (JDBC не проходит через Hibernate и в статистику не попадает).

### 22. Second-level cache
Второй уровень кэша ВНЕ транзакции: в Hibernate 6.4 аннотация `@org.hibernate.annotations.Cache(usage = CacheConcurrencyStrategy.X)` (не `@Cacheable` из Hibernate 5; для коллекции — тот же `@Cache` на поле, `usage` по умолчанию `NONE`), провайдер JCache (Caffeine, in-memory), регионы на сущность (FQCN) и на коллекцию (`FQCN.поле`), свойства `use_second_level_cache=true` / `use_second_level_cache_statistics=true`. Семантика: запись сущности не кладётся при INSERT, кладётся при LOAD, перезаписывается «на месте» при UPDATE (следующий find — 0 SQL с новым значением), удаляется при DELETE; запись коллекции кладётся при первом доступе, инвалидируется при изменении; внешнее JDBC-изменение не видно (stale) — инвалидация только через Hibernate или явный evict; evict-API `org.hibernate.Cache` (`evictEntityData(Class[, id])`, `containsEntity`, `evictAll`), статистика регионов (put/hit/miss), смена стратегии на TRANSACTIONAL (проверка через `EntityPersister` → `AccessType`). Студенческие артефакты: `@Cache`-аннотации на `Book` (сущность и/или `genres`) + `@Service BookCacheService` (создаёт студент, 9 `@Transactional`-методов: `findById`, `updatePrice`, `deleteBook`, `isBookCached`, `genresOf`, `addGenre`, `evictBook`, `evictAllBookEntries`, `resetToDatabaseState`); задания накопительные. Тесты `@SpringBootTest`, не транзакционные, `TransactionTemplate` + Hibernate Statistics; pom: `hibernate-jcache` + `caffeine:jcache`.

  затем удалены) все 10 тестов зелёные, стабильно в 2 прогонах.

### 23. N+1: обнаружение и решения
Системный каталог N+1 на СПИСКАХ по всем формам LAZY-ассоциаций/коллекций модели (Category 1—N Product, Product N—1 Category, Product N—N Tag — владельская сторона, Product — @ElementCollection), каждое лечение и его стоимость в prepared statements (Hibernate Statistics в окне `@DataJpaTest`). Задания: наивный сервисный отчёт на @OneToMany (`ProductService#categoryProductsReport` — 1 + 4 = 5, пустая коллекция тоже стоит SELECT); лечение @OneToMany через `@Query` left join fetch (`CategoryRepository#findAllWithProductsJoined` — пустая категория остаётся в результате); `@EntityGraph(attributePaths = "products")` на derived-методе с предиктом (`findByNameStartingWith` — 1 запрос, LEFT JOIN по коллекции); сравнение обоих способов в сервисном методе + record-DTO `com.example.jpalab.dto.CategoryFetchComparison` (`categoryLoadingComparison` — 2 SQL, данные равны); N+1 на @ManyToOne (`ProductRepository#findAllWithCategoryLoaded` — товар с null-категорией не теряется, LEFT-семантика); N+1 на владельском @ManyToMany (`findAllWithProductTagsLoaded` — без дублей сущностей); N+1 на @ElementCollection (`findAllWithTagsLoaded`); `@BatchSize(size = 2)` на `Tag.products` (аннотация HIBERNATE `org.hibernate.annotations.BatchSize`; в Hibernate 6.4 атрибут — `size`, НЕ `batchSize`; 5 коллекций → 1 + 3 IN-батча = 4 SQL вместо 1 + 5 = 6) + наивный цикл `ProductTagService#allTagProductNames`; плоская open interface проекция `com.example.jpalab.dto.CategoryProductPair` (`CategoryRepository#findAllCategoryProductPairs` — 1 запрос, 4 строки, у пустой категории строка с null-товаром, LAZY-коллекции не загружаются); ловушка fetch join + Pageable (count-запрос считает joined-строки: 2 + 2 + 1 = 5 вместо 3; Hibernate 6.4 ограничивает fetch join по УНИКАЛЬНЫМ сущностям — содержимое корректно, ломаются метаданные) и двухшаговая пагинация `ProductService#pageCategoriesWithProducts(Pageable)` → `Page<Category>` (count + id страницы + fetch join по id = 3 SQL на страницу). Тесты — `@DataJpaTest`; задания накопительные: 04 использует методы 02 и 03. Факты, проверенные экспериментально: @EntityGraph на to-one в Hibernate 6.4 строит LEFT JOIN (null не теряется); derived-условие `SizeGreaterThan` по коллекции Spring Data НЕ поддерживает; IN-батчи @BatchSize — отдельные prepared statements (по 1 на батч).

## Планируемые темы (24–30) — ВНЕ текущего скоупа
Задания и тесты для этих тем в текущем релизе НЕ создаются (скоуп — ровно 230 заданий тем 01–23). Перечень плановый, порядок может меняться:

- 24. Querydsl (типобезопасный DSL)
- 25. Продвинутые транзакции: уровни изоляции, long-running (остаток после темы 19: изоляция, savepoints на JDBC-уровне, длинные транзакции; propagation/rollback/noRollbackFor/readOnly/TransactionTemplate уже в теме 19)
- 26. Query cache и стратегии кэширования
- 27. Hibernate Event Listeners (@PrePersist/@PostLoad/… и их порядок)
- 28. Soft delete (soft-delete паттерн, фильтрация удалённых, ограничения)
- 29. Производительность: батчинг, fetch-стратегии, N+1 в сложных графах (базовые формы N+1 и их лечение — тема 23)
- 30. Полный маппинг коллекций (остаток после темы 15: `@OrderColumn`, колонки индекса List, `@MapKeyType`/`@MapKeyEnumerated`, ordered-коллекции)

## Границы тем (антидубли)
- Темы 01–04: только derived / JPQL / native / GROUP BY. **Запрещены** Specification, Criteria API, Querydsl (темы 13, 14, 24).
- Тема 07 (N+1) **не дублирует** темы кэширования: first-level cache упоминается только как контекст измерения, second-level cache — вообще отсутствует; кэширование — темы 21 (first-level) и 22 (second-level), query cache — плановая тема 26.
- Тема 08 (пагинация) **не дублирует** обычные фильтрации тем 01–04: каждое задание 08 обязательно использует Pageable/Slice/Sort; «просто фильтр» здесь не задаётся.
- Тема 11 (жизненный цикл) **не дублирует** сценарии транзакций плановой темы 25: здесь — состояния, identity map и REQUIRES_NEW как контракт сервиса; изоляция, savepoints, матрица propagation — только тема 25.
- Тема 12 (нюансы) **не содержит**: pessimistic locking `@Lock` (тема 20), soft delete (плановая тема 28), second-level cache (тема 22).
- Тема 13 (Specification) **не выходит за границы**: только `Specification`/`JpaSpecificationExecutor` — без прямого Criteria API (тема 14) и Querydsl (плановая тема 24); без дублей статических derived queries (01) и JPQL (02); пагинация — только в сочетании Specification + Pageable (чистая пагинация — тема 08).
- Тема 14 (Criteria API) **не выходит за границы**: только API напрямую — без Specification (тема 13) и Querydsl (плановая тема 24); повторение логических запросов тем 01–04 через Criteria разрешено (акцент на API, а не на запросе); чистая пагинация — тема 08; GROUP BY/HAVING — разрешённое исключение темы 04 в программной форме.
- Тема 15 (@ElementCollection) **не выходит за границы**: только коллекции простых значений (`Set<String>`, `Map<String, String>`) — без `@OneToMany`/`@ManyToMany` (это темы 05–06), без отдельных сущностей для элементов коллекций, без `@OrderColumn`/`@MapKeyType` (плановая тема 30), без повторения тем 05–07 и «Продвинутый маппинг типов» (тема 18); поиск по элементам — JPQL/HQL без Criteria API (тема 14) и Specification (тема 13).
- Тема 16 (@ManyToMany) **не выходит за границы**: только ассоциация `@ManyToMany` между `Product` и `Tag` — без `@ElementCollection` (тема 15), без дублирования `@ManyToOne` (тема 05) и `@OneToMany` (тема 06); общий N+1 — тема 07, здесь N+1 только в контексте коллекции `@ManyToMany`; без `@OneToOne`, наследования, `@OrderColumn`/индексации коллекций.
- Тема 17 (наследование) **не выходит за границы**: только иерархия `BaseEntity → DigitalProduct / PhysicalProduct` и создаваемые студентом иерархии `vehicle` (JOINED) / `document` (TABLE_PER_CLASS) — сущность `Product` (темы 01–16) не меняется, без `@ElementCollection` (тема 15) и `@ManyToMany` (тема 16), без дублирования жизненного цикла (тема 11); без `EXCLUSIVE`/`READ`/`NONE`-дискриминаторов, `@SecondaryTable`, `@EmbeddedId`.
- Тема 18 (embedded-типы и конвертеры) **не выходит за границы**: только `@Embeddable`/`@Embedded`, `@AttributeOverrides`/`@AttributeOverride`, `@Enumerated`, `AttributeConverter`/`@Convert`/`@Converter` на `Offer` и поле `Product.status` — без `@ElementCollection` (тема 15), без `@ManyToMany` (тема 16), без проекций и DTO (тема 10), без аудита (тема 12) и жизненного цикла (тема 11); без составных ключей (`@EmbeddedId`), `@SecondaryTable` и наследования (тема 17); `Product` меняется только добавлением поля `status`.
- Тема 19 (транзакции) **не выходит за границы**: только атрибуты `@Transactional` (`propagation` REQUIRED/REQUIRES_NEW/MANDATORY, `readOnly`, `rollbackFor`, `noRollbackFor`) + `TransactionTemplate` + правила отката по типу исключения — без уровней изоляции (у H2 только READ COMMITTED, плановая тема 25), без `@Version`-сценариев (тема 12) и pessimistic `@Lock` (тема 20), без `flush`/ActionQueue как темы (не отдельная тема курса), без дублирования жизненного цикла (тема 11: здесь — только последствия commit/rollback для состояния БД); `Product` не меняется (методы добавляются в `ProductService`; исключения `PriceSyncException`/`OverstockLimitException` создаёт студент).
- Тема 22 (second-level cache) **не выходит за границы**: только кэширование СУЩНОСТИ `Book` и её элементной коллекции `genres` (`@Cache(usage=...)`), evict/статистика/стратегии конкурентности — без query cache (плановая тема 26), без дублирования first-level cache (тема 21: здесь измеряются чтения в ДРУГИХ транзакциях), без N+1 (тема 07: в каждом тесте одна сущность и одна коллекция), без `@Version`-сценариев (тема 12: у `Book` версии нет) и без flush/ActionQueue (тема 25 в плане; здесь commit — только момент фиксации изменения и невалидации кэша).
- Тема 23 (N+1: обнаружение и решения) **не дублирует**: тему 07 (первое знакомство со стратегиями — здесь системный каталог всех форм связей и инструментов, новые артефакты и новые константы запросов), тему 10 (формы проекций — здесь проекция как инструмент УСТРАНЕНИЯ N+1, один новый DTO `CategoryProductPair`), тему 16 (механика @ManyToMany — здесь `Tag.products` только как объект @BatchSize), тему 08 (пагинация — здесь Pageable только как среда ловушки fetch join + Pageable и двухшагового решения); кэширования в теме нет (SLC — тема 22).
- Тема 09 (bulk) и тема 12 не пересекаются: 09 — механика bulk-SQL и PC, 12 — семантика `@Version`/валидации; единственная стыковая точка (bulk не поднимает version) закреплена в задании 12/09.

## Важное (скоуп)
- Проект покрывает практическую Spring Data JPA / Hibernate-часть курса, а не весь курс. За кадром: SQL-основы, JDBC, проектирование БД, кластеры и облачные БД.
- Текущий релиз: ровно 23 темы × 10 заданий = 230 заданий, 230 заранее созданных тестов. Тем 24–30 в репозитории нет и их не создавать без отдельного запроса.
- `answers/` не создаётся; каждое задание проверяется unit-тестом.
