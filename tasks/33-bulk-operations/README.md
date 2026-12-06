# Тема 33: Bulk operations и persistence context

## Что изучаем
- **Bulk UPDATE/DELETE (`@Modifying`) меняет БД напрямую, МИНУЯ
  persistence context.** Загруженные managed-экземпляры при этом НЕ
  обновляются: в памяти старые значения, `em.contains()` по-прежнему
  true — в памяти и в БД два разных «мира».
- **Устаревший managed-экземпляр не «грязный»**: in-memory ==
  snapshot, поэтому при коммите Hibernate НЕ шлёт построчный UPDATE —
  bulk-значение **переживает коммит**. (И наоборот: если после bulk
  изменить устаревший экземпляр — dirty-checking перепишет bulk;
  механика dirty checking — тема 28, здесь это лишь следствие.)
- **`clearAutomatically = true`**: сразу после bulk persistence
  context очищается — старый экземпляр detached, повторный `em.find`
  возвращает НОВЫЙ экземпляр (новая идентичность) уже с актуальными
  данными из БД.
- **`flushAutomatically = true`**: pending-изменения PC выгружаются в
  БД **перед** bulk-запросом — bulk видит (и переписывает) то, что ещё
  секунду назад было только в памяти.
- **Bulk DELETE и «призрак»**: managed-экземпляр, загруженный до bulk
  DELETE, остаётся в PC (contains == true, поля на месте), а строки в
  БД больше нет. С `clearAutomatically` призрака не остаётся, повторный
  `em.find` — null.
- **Повторный `em.find`**: без clear — тот же экземпляр из кэша
  первого уровня со СТАРЫМИ данными (новый SELECT не делается); с
  clear — новый экземпляр с актуальными данными.
- **Коллекция родителя**: уже инициализированная коллекция хранит
  старые managed-объекты (сумма расходится с БД); неинициализированная
  LAZY-коллекция после bulk делает новый SELECT и отдаёт свежие данные
  — «рассинхрон» только у того, кто уже загрузил.
- **Ловушка**: решение, принятое по данным из инициализированной
  коллекции до bulk, молча принимается по устаревшим значениям —
  ни исключений, ни логов, только расхождение с БД.

## Контракт реализации (общий для всех 10 заданий)
Студент создаёт **два** файла в `src/main/java`:

1. `com.example.jpalab.repository.BulkPcProbeRepository` — интерфейс,
   наследующий `JpaRepository<Product, Long>`, с 6 bulk-методами
   (сигнатуры — в файлах заданий 01, 03, 04, 05, 07):

   ```java
   @Modifying
   @Query("update Product p set p.price = :price where p.category.id = :categoryId")
   int updatePricesByCategory(Long categoryId, BigDecimal price);

   @Modifying(clearAutomatically = true)
   @Query("update Product p set p.price = :price where p.category.id = :categoryId")
   int updatePricesByCategoryCleared(Long categoryId, BigDecimal price);

   @Modifying(flushAutomatically = true)
   @Query("update Product p set p.price = :price where p.category.id = :categoryId")
   int updatePricesByCategoryFlushing(Long categoryId, BigDecimal price);

   @Modifying
   @Query("delete from Product p where p.id = :id")
   int deleteProductById(Long id);

   @Modifying(clearAutomatically = true)
   @Query("delete from Product p where p.id = :id")
   int deleteProductByIdCleared(Long id);

   @Modifying
   @Query("delete from Product p where p.category.id = :categoryId")
   int deleteProductsByCategory(Long categoryId);
   ```

2. `com.example.jpalab.service.BulkOperationsService` — `@Service`
   (имя бина — строго `bulkOperationsService`), полей:
   `@PersistenceContext EntityManager em`, репозиторий выше,
   `TransactionTemplate` (на `PlatformTransactionManager`).
   Задания кумулятивные: каждое добавляет один публичный метод
   (сигнатуры и отчёты — в файлах заданий).

Правила сценариев:
- Сущности — **стартовый код без изменений**: `Category` (таблица
  `categories`, 1—N `products`) и `Product` (таблица `products`: id,
  name, price, stock_quantity, created_at, updated_at, **version**,
  category_id, status).
- Фикстуры создаёт сам метод (категория с именем из аргумента и
  товар(ы) `<catName>-P1`, `<catName>-P2` … по цене 100,
  `stockQuantity = 1`); имена фикстур начинаются с `T33-`, чтобы тест
  мог их очистить.
- Сценарные транзакции — **внутри методов студента**
  (`TransactionTemplate`); метод возвращает отчёт `Object[]`
  (состав — в файле задания; значения — из памяти/БД внутри tx).
- Тесты: `@SpringBootTest` (пакет `com.example.jpalab.tasks.t33`),
  НЕ транзакционные: SQL — `SqlCapture`; состояние БД — native-SELECT
  через `JdbcTemplate` (мимо L1-кэша); очистка — в `@AfterEach`
  (`delete from products where name like 'T33-%'`, затем
  `delete from categories where name like 'T33-%'`).

## Задания
| # | Файл | Название | Сложность |
|---|------|----------|-----------|
| 1 | TASK-01.md | Bulk UPDATE: изменение в БД одним запросом | 1 |
| 2 | TASK-02.md | Bulk UPDATE и managed entity: в PC данные старые | 2 |
| 3 | TASK-03.md | clearAutomatically = true: PC очищен после bulk UPDATE | 3 |
| 4 | TASK-04.md | flushAutomatically = true: pending-изменения — до bulk | 4 |
| 5 | TASK-05.md | Bulk DELETE: удаление в БД одним запросом | 5 |
| 6 | TASK-06.md | Bulk DELETE и managed entity: «призрак» остаётся в PC | 6 |
| 7 | TASK-07.md | Bulk DELETE + clearAutomatically: призрака нет | 7 |
| 8 | TASK-08.md | Bulk UPDATE и повторный em.find: какие данные вернутся | 8 |
| 9 | TASK-09.md | Bulk UPDATE и повторный доступ к коллекции: рассинхрон | 9 |
| 10 | TASK-10.md | Ловушка: решение по устаревшему persistence context | 10 |

## Ключевые факты стека (Hibernate 6.4.4 / Spring Boot 3.2 / H2 — проверены экспериментально)
- bulk UPDATE `@Modifying` без флага: managed-экземпляр, загруженный
  до bulk, в памяти со СТАРОЙ ценой, `em.contains` == true; построчных
  UPDATE при коммите **нет** (экземпляр не грязный); bulk-значение
  переживает коммит.
- `clearAutomatically = true` (update): после bulk `em.contains(inst1)`
  == false, повторный `em.find` — новый экземпляр (информация из БД,
  идентичность другая).
- **Факт auto-flush**: в этом стеке JPQL bulk UPDATE **автоматически**
  выгружает dirty managed-экземпляры затронутой сущности даже **без**
  `flushAutomatically` (в SQL-логе построчный UPDATE с version-guard
  стоит перед JPQL bulk-UPDATE). Флаг превращает случайное поведение
  провайдера в декларативную гарантию — на неё можно полагаться
  независимо от деталей auto-flush.
- `flushAutomatically = true`: dirty-изменение (150) выгружается перед
  bulk (250) → в БД 250 (bulk переписал), в памяти у экземпляра 150.
- bulk DELETE без флага: «призрак» — `em.contains` == true, поля
  на месте, строки в БД нет; `delete from categories` — 0 (bulk
  знает только про свою таблицу).
- bulk DELETE с `clearAutomatically = true`: `em.contains` == false,
  повторный `em.find` — null.
- Повторный `em.find` после bulk UPDATE: без clear — тот же экземпляр
  (identity) со старыми данными; с clear — новый экземпляр с новыми.
- Инициализированная `Category.products` после bulk: элементы — те же
  managed-объекты со старыми ценами (сумма 200 против 500 в БД);
  неинициализированная коллекция после bulk: новый SELECT — данные
  свежие (250).
- `Product` имеет `@Version`: любой ПОСТРОЧНЫЙ UPDATE/DELETE содержит
  guard по `version`, bulk — никогда. Тесты темы разделяют построчные
  и bulk-запросы именно по этому признаку.
- bulk UPDATE не трогает `updated_at` и `version` (обход JPA — тема 09,
  здесь это не проверяется).

## Границы темы
- Не дублируем тему 09 (@Modifying): там объект изучения — сама
  механика bulk (первый UPDATE/DELETE, IN-параметры, обход cascade и
  @Version, флаги как семантика запроса). Здесь bulk — **зонд**,
  а объект изучения — **состояние persistence context после bulk**:
  stale managed-экземпляры, идентичность, `em.contains`, коллекции.
  Задания 01/05 сознательно минимальны — это вход в тему, а не
  повторение темы 09.
- Не дублируем тему 25 (flush/ActionQueue): там — порядок DML внутри
  очереди; здесь порядок «dirty → bulk» проверяется только в задании 04
  и только как семантика `flushAutomatically`, без изучения очереди.
- Не дублируем тему 28 (dirty checking/snapshot): факт «stale == не
  грязный → нет UPDATE при коммите» используется как доказательство
  рассинхрона, а не изучается.
- Не дублируем тему 21 (first-level cache): там — сама механика identity
  map (find/contains); здесь кэш целенаправленно **портится извне**
  (bulk-запросом) и изучается реакция.
- `em.refresh()`, `em.clear()` вручную, `@Lock`, уровни изоляции —
  вне темы (задание 03/07 дают очистку **автоматически**, через
  атрибут `@Modifying`).

## Как проверять задание
1. Создайте/дополните два артефакта (репозиторий + сервис) по
   контракту выше.
2. Запустите команду из блока «Тест для проверки» в файле задания.
3. Задание выполнено, когда тест зелёный и выполнены пункты
   «Критерий приёмки».

Решения в этой папке не раскрываются.
