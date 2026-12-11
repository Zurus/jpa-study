# Тема 44: Batch update и массовые операции

## Чему учит тема

Как устроена МАССОВАЯ ОПЕРАЦИЯ над набором строк как единица работы:
вставка партии, bulk UPDATE/DELETE целого набора, условия и их границы,
атомарность при частичном сбое, и «гигиена» persistence context после
bulk — ручная очистка, версионная и аудиторская колонки, ловушка
многошаговой batch-конвейера на stale-данных.

Объект изучения — `Product` (таблица `products`: id, name, price,
stock_quantity, created_at, updated_at, version, status) — стартовый
код без изменений. «Партия» в теме — бизнес-набор строк с общим
префиксом имени `T44-<NN>`; тест создаёт фикстуры с этим префиксом, и
именно они — границы batch-операций.

## Суть темы

- **saveAll()** — точка входа batch-вставки: логически одна операция
  над списком, но у `Product` (IDENTITY) каждый INSERT выполняется
  немедленно при persist, id выдаются сразу, а Auditing заполняет
  `created_at`/`updated_at` и `@Version` стартует с 0 (задание 01).
- **Bulk UPDATE/DELETE** — одно JPQL-выражение на всю партию: один
  SQL-вызов для N строк, возвращаемое значение — число затронутых
  строк; условия (статус, порог остатка) задают ГРАНИЦУ операции —
  строки вне условия не трогаются (задания 02–05).
- **Атомарность партии**: одна битая строка (нарушение Bean
  Validation) роняет весь `saveAll`: валидация срабатывает на
  pre-insert, валидные INSERTы до неё физически выполняются, но
  откат транзакции убирает их из БД — частичных результатов нет
  (задание 06).
- **Гигиена PC после bulk**: bulk меняет БД, минуя persistence
  context. Практика смешанной транзакции «загрузил → bulk → дальше
  работать со свежими данными» — явный `em.clear()` после bulk
  (задание 07). Версионная колонка `version` и аудиторская
  `updated_at` bulk-запрос НЕ трогает: построчные обновления после
  bulk проходят без ложных конфликтов, но счётчик версий и аудиторский
  след «не знают» о bulk (задания 08–09).
- **Ловушка конвейера**: решение, принятое по данным из PC ДО bulk,
  может недействительным сделать СОСЕДНЮЮ batch-операцию: второй bulk
  с WHERE по «старой» цене не находит ни одной строки и молча делает
  ничего (задание 10).

## Артефакт студента

Два файла в `src/main/java`:

1. `com.example.jpalab.repository.ProductBatchRepository` — интерфейс,
   наследующий `JpaRepository<Product, Long>`, с 5 bulk-методами
   (задания накопительные: метод появляется в файле своего задания,
   полный контракт — ниже):

   ```java
   @Modifying
   @Query("update Product p set p.price = :price where p.name like :prefix")
   int repriceBatch(String prefix, BigDecimal price);

   @Modifying
   @Query("delete from Product p where p.name like :prefix and p.status = com.example.jpalab.entity.ProductStatus.INACTIVE")
   int deleteInactiveByPrefix(String prefix);

   @Modifying
   @Query("update Product p set p.price = p.price * :factor where p.name like :prefix and p.status = com.example.jpalab.entity.ProductStatus.ACTIVE and p.stockQuantity >= :minStock")
   int discountEligible(String prefix, BigDecimal factor, int minStock);

   @Modifying
   @Query("delete from Product p where p.name like :prefix and p.stockQuantity = 0 and p.status in (com.example.jpalab.entity.ProductStatus.INACTIVE, com.example.jpalab.entity.ProductStatus.DISCONTINUED)")
   int purgeOutOfStock(String prefix);

   @Modifying
   @Query("update Product p set p.stockQuantity = p.stockQuantity + 1 where p.name like :prefix and p.price = :oldPrice")
   int touchOldPrices(String prefix, BigDecimal oldPrice);
   ```

2. `com.example.jpalab.service.ProductBatchService` — `@Service`
   (имя бина — строго `productBatchService`); конструктор:
   `ProductRepository`, `ProductBatchRepository`,
   `PlatformTransactionManager` (из него — `TransactionTemplate`);
   поле `@PersistenceContext EntityManager em`. Десять накопительных
   методов (стартовый код — в TASK-01.md):

   1. `List<Long> saveBatch(String prefix, int count)`;
   2. `int repriceAll(String prefix, BigDecimal newPrice)`;
   3. `int removeInactive(String prefix)`;
   4. `int discountEligible(String prefix, BigDecimal factor, int minStock)`;
   5. `int purgeOutOfStock(String prefix)`;
   6. `Map<String, Object> saveBatchWithFailure(String prefix, int count, int badIndex)`;
   7. `Map<String, Object> clearAfterBulk(String prefix)`;
   8. `Map<String, Object> versionAfterBulk(String prefix, int perRowCount)`;
   9. `Map<String, Object> auditingAfterBulk(String prefix)`;
   10. `Map<String, Object> staleBatchTrap(String prefix)`.

Правила сценариев:

- Сущности — **стартовый код без изменений** (`Product`,
  `ProductStatus` уже существуют; новых таблиц/полей в теме нет).
- Фикстуры создаёт ТЕСТ (товары `<prefix>-P1`, `<prefix>-P2` …,
  без категории и коллекций); имена начинаются с `T44-`, тест
  очиляет их в `@AfterEach`.
- Сценарные транзакции — **внутри методов студента**
  (`TransactionTemplate`); метод возвращает отчёт (`int`, `List<Long>`
  или `Map<String, Object>` — состав в файле задания).
- Загрузка/чтение batch-набора сервисом — JPQL-SELECT по `em`
  (`select p from Product p where p.name like :prefix order by p.id`)
  и native-SELECT (мимо L1-кэша) — в пределах задания.
- Тесты: `@SpringBootTest` (пакет `com.example.jpalab.tasks.t44`),
  НЕ транзакционные: SQL — `SqlCapture` (число выражений по типу);
  состояние БД — native-SELECT через `JdbcTemplate` (мимо L1-кэша);
  очистка — в `@AfterEach` (`delete from products where name like
  'T44-%'`).

## Задания

| # | Файл | Название | Сложность |
|---|------|----------|-----------|
| 1 | TASK-01.md | saveAll() на партию Products | 1 |
| 2 | TASK-02.md | Bulk update цен всей партии одним запросом | 2 |
| 3 | TASK-03.md | Bulk delete неактивных Products | 3 |
| 4 | TASK-04.md | Bulk update с условием: скидка по составному фильтру | 4 |
| 5 | TASK-05.md | Bulk delete с условием: purge мёртвых товаров | 5 |
| 6 | TASK-06.md | Частичный сбой: одна битая строка откатывает saveAll | 6 |
| 7 | TASK-07.md | Очистка persistence context после bulk update (ручной em.clear()) | 7 |
| 8 | TASK-08.md | Bulk update и @Version: версия не в курсе о bulk | 8 |
| 9 | TASK-09.md | Bulk update и Auditing: аудиторский след слеп к bulk | 9 |
| 10 | TASK-10.md | Ловушка: второй bulk по stale-данным PC — no-op | 10 |

## Факты стека (Hibernate 6.4.4 / Spring Boot 3.2 / H2 — проверены экспериментально)

- `saveAll` 5 `Product` (IDENTITY): ровно 5 выражений
  `insert into products` (по одному на строку — IDENTITY-INSERT
  немедленный, при persist); id назначены сразу, у всех `version` = 0,
  `created_at`/`updated_at` заполнены Auditing.
- `saveAll` со списком [валидные …, битая (price = -1.00 →
  @PositiveOrZero), валидные …]: валидные INSERTы ПЕРЕД битой строкой
  физически выполняются (каждый — своё выражение), затем
  `jakarta.validation.ConstraintViolationException` уходит за границу
  `tx.execute` — `TransactionTemplate` откатывает транзакцию и в БД
  0 строк партии. Исключение не переоборачивается Spring-трансляцией
  (остановится `ConstraintViolationException`).
- JPQL bulk в Hibernate 6.4 принимает арифметику с параметром
  (`p.price * :factor`) и полные литералы enum
  (`p.status = com.example.jpalab.entity.ProductStatus.ACTIVE`,
  `p.status in (INACTIVE, DISCONTINUED)`); порог `stockQuantity >= :minStock`
  граница включительно.
- bulk UPDATE НЕ двигает `updated_at` (значение колонки до и после
  bulk тождественно) и НЕ двигает `version` (0 → 0 у всех затронутых
  строк). Построчный save после bulk (свежая загрузка): один
  `update products` с version-guard (`... where id = ? and version = ?`),
  `updated_at` меняется ТОЛЬКО у этой строки, `version` 0 → 1.
- `em.clear()` в середине транзакции после bulk: `em.contains`
  становится false, повторный `em.find` — НОВАЯ инстанция (ссылка
  отличается) со свежими данными из БД; в SQL-логе после clear — новый
  SELECT (без clear тот же `em.find` отдал бы кэшированную инстанцию
  без SQL).
- Конвейер «загрузил партию → bulk #1 (цена 100 → 200) → посчитал по
  памяти, сколько строк «ещё по-старому» (все) → bulk #2
  (`stock = stock + 1 where price = 100`)»: bulk #2 затронул 0 строк
  (в БД цены уже 200) — итоговые остатки не изменились; второй
  bulk-шаг конвейера молча стал no-op.

## Границы темы (что НЕ повторяем)

- **Тема 09 (@Modifying)** — механика самого bulk-запроса (первый
  UPDATE/DELETE, IN-параметры, несколько SET-полей, обход cascade и
  @Version, флаги как семантика запроса). Здесь bulk — инструмент
  batch-операции над бизнес-набором: объект изучения — результат
  операции (affected, состояние БД, «одно выражение на N строк»,
  границы условий) и взаимодействие bulk с batch-контекстом, а не
  синтаксис JPQL-модификатора.
- **Тема 26 (JDBC batching)** — КАК Hibernate отправляет DML
  (executeBatch, batch_size, IDENTITY vs SEQUENCE, order_inserts/
  order_updates). Здесь JDBC-батчи НЕ измеряются: «одно выражение на
  N строк» (задание 02) — свойство bulk-SQL (одно JPQL-выражение =
  одно SQL-выражение), а не JDBC-батчинг; 5 INSERT от saveAll
  (задание 01) — среда фиксации id/auditing, а не индикатор батчинга.
- **Тема 33 (Bulk operations и persistence context)** — СОСТОЯНИЕ PC
  после bulk: stale-инстансы, `clearAutomatically`/`flushAutomatically`
  как атрибуты запроса, «призраки» после bulk DELETE, рассинхрон
  коллекций, ловушка «решение (скидка) по stale-сумме» (33/10). Здесь:
  задание 07 — РУЧНОЙ `em.clear()` как практика сервиса в смешанной
  транзакции (у 33/03 очистка — флагом самого запроса; здесь —
  решение сервиса в batch-потоке); задание 10 — не бизнес-решение по
  stale-значениям, а СЛЕДУЮЩИЙ bulk-шаг, чей WHERE перестал
  соответствовать БД после первого bulk (33/10 «решает скидку по старой
  сумме», здесь «чинит строки» вторым SQL, затронувшим 0 строк);
  задания 08/09 — аудит колонок version/updated_at после bulk
  (в теме 33 это зафиксированный факт, а не тестируемый объект).
- **Тема 12 (Bulk @Modifying и @Version / Auditing)** — 12/09: ловушка
  одной строки (save stale-копии перетирает bulk и поднимает version);
  12/04: «пустой» flush не двигает `@LastModifiedDate`. Здесь: задание
  08 — дрейф версии на ЦЕЛОЙ партии (5 строк изменены, версии не
  сдвинулись; построчные обновления после bulk со СВЕЖЕЙ загрузкой
  проходят без ложного конфликта — «недоучёт» версии); задание 09 —
  N строк bulk → 0 строк с изменённым `updated_at`, затем
  построчный контрольный ряд (одна строка — изменилась).
- **Тема 21 (First-level cache)** — механика identity map
  (find/contains/clear как объект). Здесь `em.contains`/`em.find` —
  только средство убедиться, что ручной `em.clear()` сделал PC
  пригодным для свежих чтений (задание 07).
- **Темы 25/28 (flush/ActionQueue, dirty checking)** — порядок DML в
  очереди и механика снапшотов не изучаются: счёты SQL здесь —
  «сколько выражений какого типа», а не их порядок.

## Как проверять задание

1. Создайте/дополните два артефакта (репозиторий + сервис) по
   контракту выше.
2. Запустите команду из блока «Тест для проверки» в файле задания.
3. Задание выполнено, когда тест зелёный и выполнены пункты
   «Критерий приёмки».

Решения в этой папке не раскрываются.
