# Тема 34: Custom repository implementations

## Что изучаем
- **Конвенция фрагмента**: интерфейс `ProductRepositoryCustom` (только
  сигнатуры) + класс `ProductRepositoryImpl` (реальный Java-код).
  Spring Data сам подключает бин-реализацию `ProductRepositoryCustom`
  в прокси `ProductRepository`: прокси derived/@Query-методы исполняет
  сама, а методы из Custom-интерфейса **делегирует в реализацию**.
- **Фрагмент — место, где живёт обычный Java-код**: несколько запросов
  подряд, циклы, группировка и сортировка в памяти, результат первого
  запроса как параметр второго, ранний выход. Всё, что нельзя (или не
  хочется) выражать одной декларацией на интерфейсе.
- **EntityManager в реализации**: `em.createQuery` (типизированный и
  нетипизированный), `em.createNativeQuery` — SQL с именами колонок
  (`stock_quantity`, `category_id`), а не атрибутами сущности.
- **Что нельзя выразить запросом на интерфейсе**: арифметическое
  выражение в ORDER BY и в агрегате (`price * stockQuantity` —
  «стоимость остатка»), многофазный паттерн «агрегат → детали»,
  «первая группа, удовлетворяющая условию, по порядку id», топ-N
  на группу.
- **Комбинация форм запросов**: фрагмент-«клей» может не писать
  собственный JPQL, а склеивать собственные derived-методы
  репозитория (самоинъекция `@Lazy ProductRepository` разбивает
  цикл «репозиторий → фрагмент → репозиторий»).
- **Fragment-методы выполняются БЕЗ транзакции** (проверено):
  прокси репозитория транзакцию для них не открывает (в отличие от
  derived/@Query-методов). Чтение при этом ТИХО работает — Hibernate
  исполняет каждый запрос в режиме auto-commit. Запись без
  `@Transactional` ТИХО ТЕРЯЕТСЯ: сущность изменена в памяти, метод
  отработал без исключений, а в БД — старые значения (ловушка 10).
- **Fragment без транзакции и LAZY**: сессия закрывается сразу после
  каждого запроса — LAZY-ассоциация на возвращённой сущности
  инициализироваться не может (нет открытой сессии/транзакции),
  поэтому запрос выбирает скалярные кортежи, а не сущности.

## Контракт реализации (общий для всех 10 заданий)
Студент создаёт **два** файла в `src/main/java/com/example/jpalab/repository/`
и вносит **одну** правку в стартовый `ProductRepository`:

1. `ProductRepositoryCustom` — интерфейс с 10 сигнатурами
   (каждое задание добавляет одну; сигнатуры — в разделе ниже):

   ```java
   public interface ProductRepositoryCustom {

       long productsInCategory(String categoryName);                              // 01
       List<Product> topByStockValue(String categoryName, int limit);             // 02
       BigDecimal totalStockValue(String categoryName);                           // 03
       List<String> productNamesAboveCategoryAverage(String categoryName);        // 04
       List<String> productNamesOrderedBySqlValue(String categoryName);           // 05
       Map<String, String> mostExpensiveProductPerCategory();                     // 06
       List<Product> productsInCategoryWithNames(String categoryName,
                                                 List<String> names);             // 07
       Long findCategoryIdByTotalValueAtLeast(BigDecimal totalValue);             // 08
       List<Product> productsOfRichestCategory();                                 // 09
       int bumpStockInCategory(String categoryName, int delta);                   // 10
   }
   ```

2. `ProductRepositoryImpl` — класс-реализация, аннотация `@Repository`,
   поле `@PersistenceContext EntityManager em` (для задания 07
   дополнительно — `@Autowired @Lazy ProductRepository self`):

   ```java
   @Repository
   public class ProductRepositoryImpl implements ProductRepositoryCustom {
       @PersistenceContext
       private EntityManager em;
       // TODO: 10 методов, по одному на задание (кумулятивно)
   }
   ```

3. Одна правка в стартовом `ProductRepository` — добавить
   `ProductRepositoryCustom` в `extends` (существующие методы
   не трогать):

   ```java
   public interface ProductRepository extends JpaRepository<Product, Long>,
           JpaSpecificationExecutor<Product>, ProductRepositoryCustom {
       // существующие методы без изменений
   }
   ```

4. Задание 07 дополнительно требует два derived-метода в
   `ProductRepository` (сигнатуры — в TASK-07.md).

Правила сценариев:
- Сущности — **стартовый код без изменений**: `Category` (таблица
  `categories`, 1—N `products`) и `Product` (таблица `products`: id,
  name, price, stock_quantity, created_at, updated_at, version,
  category_id, status).
- Фикстуры создаёт **тест** (не метод студента): категории
  `T34-A` / `T34-B` (в части заданий пустая `T34-C`) и товары
  `T34-A1` (цена 10, остаток 1), `T34-A2` (5, 4), `T34-A3` (50, 1),
  `T34-B1` (25, 1), `T34-B2` (25, 2). Стоимость остатка:
  A1 = 10, A2 = 20, A3 = 50, B1 = 25, B2 = 50; суммы по категориям:
  A = 80, B = 75.
- Тесты: `@SpringBootTest` (пакет `com.example.jpalab.tasks.t34`),
  НЕ транзакционные; метод студента вызывается **через прокси
  `ProductRepository`** (рефлексивно, по точной сигнатуре); SQL —
  `SqlCapture` вокруг вызова; состояние БД — native-SELECT через
  `JdbcTemplate`; очистка — в `@AfterEach`
  (`delete from products where name like 'T34-%'`, затем
  `delete from categories where name like 'T34-%'`).
- Сигнатуры методов — **строго** из контракта выше: тест ищет метод
  рефлексивно по имени и типам параметров (примитивные `int`/`long` —
  не `Integer`/`Long`).

## Задания
| # | Файл | Название | Сложность |
|---|------|----------|-----------|
| 1 | TASK-01.md | Провода: конвенция `<Base>Custom` + `<Base>Impl` | 1 |
| 2 | TASK-02.md | ORDER BY по вычисленному выражению | 2 |
| 3 | TASK-03.md | Скалярный агрегат с арифметикой: sum(price * stock) | 3 |
| 4 | TASK-04.md | Два запроса: результат первого — параметр второго | 4 |
| 5 | TASK-05.md | Нативный запрос внутри реализации | 5 |
| 6 | TASK-06.md | «Максимум в каждой группе» — логика в Java | 6 |
| 7 | TASK-07.md | Фрагмент-«клей»: композиция собственных derived-методов | 7 |
| 8 | TASK-08.md | GROUP BY + бизнес-скан с ранним выходом | 8 |
| 9 | TASK-09.md | Двухфазный паттерн «агрегат → детали» | 9 |
| 10 | TASK-10.md | Ловушка: запись в fragment без транзакции теряется | 10 |

## Ключевые факты стека (Hibernate 6.4.4 / Spring Boot 3.2 / H2 — проверены экспериментально)
- Fragment-метод, вызванный через прокси `ProductRepository`:
  `TransactionSynchronizationManager.isActualTransactionActive()` == false,
  `isSynchronizationActive()` == false — прокси НЕ открывает транзакцию
  для методов из `ProductRepositoryCustom` (для derived/@Query-методов
  у прокси есть своя транзакционная обёртка).
- Нетранзакционный JPQL SELECT при этом **работает**: Hibernate 6
  исполняет запрос короткой «автокоммит-сессией»; сессия закрывается
  сразу после запроса — поэтому LAZY-прокси на возвращённых сущностях
  инициализировать уже нельзя (нужно выбирать скаляры).
- Запись без транзакции **теряется молча**: `em.find` +
  `setStockQuantity(+100)` — без исключений, а native-SELECT после
  вызова показывает старое значение (в проверке: 5 → всё ещё 5,
  а не 105).
- `@Transactional` на методе `ProductRepositoryImpl`: бин фрагмента
  проксируется (CGLIB), коммит происходит внутри вызова —
  dirty-checking flush (построчные UPDATE с version-guard) попадает
  в SQL-лог того же окна `SqlCapture`.
- `sum(price * stockQuantity)` в этом стеке возвращает `BigDecimal`,
  а `avg(price)` — **`Double`** (H2 + Hibernate 6.4): результат avg
  принимайте как `Number` и конвертируйте (задание 04).
- Самоинъекция `@Autowired @Lazy ProductRepository self` в
  `ProductRepositoryImpl` работает: цикл зависимостей разбивает
  ленивая прокси; derived-вызовы через `self` исполняются
  как обычные запросы репозитория (задание 07).
- Фикстуры, сохранённые через `productRepository.save` из
  нетранзакционного теста, — committed (прокси SimpleJpaRepository
  открывает транзакцию на сохранение); в SQL-лог окна
  `SqlCapture` они не попадают (сохраняются до `start()`).

## Границы темы
- Не дублируем тему 01 (derived queries): derived-имена здесь —
  **ингредиент** (задание 07 добавляет два derived-метода), конвенция
  именования не изучается.
- Не дублируем тему 02 (JPQL @Query): HQL в коде фрагмента — не
  @Query-шаблон на интерфейсе; основы HQL предполагались, новые
  конструкции темы 02 не повторяются.
- Не дублируем тему 03 (native query): там `nativeQuery = true`
  в `@Query` на интерфейсе; здесь `em.createNativeQuery` в реализации
  (задание 05) — другой механизм, те же SQL-возможности.
- Не дублируем тему 04 (GROUP BY): GROUP BY здесь — средство
  задач 08/09 (кортежи id + сумма), а не объект изучения; NULL-семантика
  агрегатов и HAVING не проверяются.
- Не дублируем тему 10 (projections): новые формы проекций
  (interface/record/class через @Query) НЕ создаются; промежуточные
  `Object[]`-кортежи в заданиях 06/08/09 — позиции строк внутреннего
  запроса, а не контракт возврата; наружу возвращаются сущности,
  `Map`, `Long`, `int`.
- Не дублируем тему 13 (Specifications): динамические предикаты
  не строятся.
- Не дублируем тему 14 (Criteria API): `CriteriaBuilder` не
  используется — только HQL и нативный SQL.
- Не дублируем тему 23 (N+1): требования «один запрос, а не цикл»
  в заданиях 06/08/09 — условие контракта на сложность в Java,
  а не урок N+1 (без Statistics, без fetch-стратегий).
- Не дублируем тему 33 (bulk operations): запись в задании 10 идёт
  row-level UPDATE через dirty-checking managed-сущностей (flush
  транзакции реализации), без `@Modifying`; реакция PC на внешний
  bulk здесь не изучается.

## Как проверять задание
1. Создайте/дополните `ProductRepositoryCustom` и
   `ProductRepositoryImpl` (и одну правку в `ProductRepository`)
   по контракту выше.
2. Запустите команду из блока «Тест для проверки» в файле задания.
3. Задание выполнено, когда тест зелёный и выполнены пункты
   «Критерий приёмки».

Решения в этой папке не раскрываются.
