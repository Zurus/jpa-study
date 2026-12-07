# Тема 37. Aggregate consistency: Order и OrderItems

## Чему учит тема
- Как создать и поддерживать согласованность агрегата Order + OrderItem.
- Как различать входные точки изменения: создание, добавление, обновление, удаление, полная синхронизация.
- Почему производная величина агрегата (totalAmount) пересчитывается при каждом изменении.
- Почему инвариант (quantity не отрицательный) проверяется ДО flush.
- Почему CANCELLED-заказ менять нельзя и как это закрепить в сервисе.
- Почему создание агрегата — атомарное: при ошибке не остаётся ни Order, ни элементов.
- Почему detached-агрегат не сохраняется без merge.

## Контракт реализации (общий для всех 10 заданий)

Заказ — агрегат: `Order` (таблица `orders`) и его элементы `OrderItem`
(таблица `order_items`, коллекция `Order.items` —
`@OneToMany(mappedBy = "order", cascade = ALL, orphanRemoval = true)`).
Входной DTO — `OrderItemDto(id, productId, quantity, price)` (стартовый
код): `id == null` — новый элемент, `id != null` — существующий.
Цена и количество фиксируются в элементе (актуальный `Product.price`
при сохранении не читается).

Студент создаёт ОДИН сервис в `src/main/java` (накопительный:
задания последовательно добавляют методы и уточняют их поведение):

`com.example.jpalab.service.OrderAggregateService`
(бин `orderAggregateService`), `@Service`. Инъекты — на выбор
студента: `EntityManager` (`@PersistenceContext`),
`ProductRepository` / `OrderRepository` / `OrderItemRepository`,
`PlatformTransactionManager` (или `TransactionTemplate`, построенный
на нём). Каждое сценарное изменение выполняется **внутри своей
транзакции** (`TransactionTemplate` или `@Transactional`).

| # | Метод |
|---|-------|
| 01, 09 | `Long createOrder(List<OrderItemDto> items)` |
| 02 | `void addOrderItem(Long orderId, OrderItemDto item)` |
| 03 | `void updateOrderItem(Long orderId, OrderItemDto updated)` |
| 04 | `void removeOrderItem(Long orderId, Long itemId)` |
| 05–08 | `OrderItemsSyncResult synchronizeOrderItems(Long orderId, List<OrderItemDto> incomingItems)` |
| 08 | `void cancelOrder(Long orderId)` |
| 10 | `Object[] detachedOrderModification(Long orderId, List<OrderItemDto> intendedItems)` |

### `createOrder` (задание 01; уточняется заданием 09)

- Внутри одной транзакции: новый `Order` (статус NEW — значение
  `@Builder.Default`), для каждого DTO — новый `OrderItem` (товар по
  `productId`, quantity, price) **с обратной ссылкой**
  `item.setOrder(order)` и добавлением в коллекцию управляемого
  заказа; сохранение элементов делает cascade маппинга. Возврат —
  id созданного заказа.
- Задание 09: **все** `productId` должны существовать в БД — иначе
  `IllegalArgumentException` до commit (полный откат: не остаётся ни
  строки orders, ни строк order_items, даже валидные элементы не
  сохраняются «частично»).

### `synchronizeOrderItems` (задания 05–08)

- Работает с **управляемым** Order **внутри транзакции**
  (`em.find(Order.class, orderId)`); коллекцию `items` **изменяет
  на месте** (add/remove у загруженной коллекции).
- DTO без id: новый `OrderItem`, обратная ссылка + добавление в
  коллекцию управляемого заказа.
- DTO с id **собственного** элемента (`item.order.id == orderId`):
  обновление **количества и цены** существующей строки (id строки
  сохраняется). `productId` обновляющего DTO **не применяется** —
  элемент остаётся на своём товаре (сокращение контракта темы;
  смена товара — через новую DTO без id и удаление старой).
- Элемент заказа, отсутствующий во входной коллекции: удаление
  **orphanRemoval** (из managed-коллекции; `repository.deleteById()`
  не используется).
- DTO с id **чужого** (другого заказа) или **несуществующего**
  элемента — не применяется (счётчик `ignored`); элементы других
  заказов не трогаются.
- Пустая входная коллекция — допустима: удаляются все элементы
  данного заказа (только этого заказа).
- Задание 06: после применения изменений **пересчитать
  `totalAmount`** управляемого Order: сумма `quantity * price` по
  оставшимся элементам (запись поля — dirty UPDATE строки orders).
- Задание 07: любое DTO с `quantity < 0` в входной коллекции —
  `IllegalArgumentException` **до commit** (проверка в памяти, до
  flush; транзакция откатывается, частичных изменений в БД нет).
- Задание 08: если `order.getStatus() == CANCELLED` —
  `IllegalStateException` (до любых изменений).

### `OrderItemsSyncResult` (стартовый код, `com.example.jpalab.dto`)

| Поле | Смысл |
|------|-------|
| `created` | создано новых элементов (DTO без id) |
| `updated` | обновлено существующих элементов (DTO со своим id) |
| `deleted` | удалено элементов, отсутствующих во входной коллекции |
| `ignored` | не применено DTO (чужой или несуществующий id) |

### `cancelOrder` (задание 08)

- Внутри транзакции: `em.find(Order.class, orderId)` +
  `setStatus(CANCELLED)` (одиночный UPDATE строки orders).

### `detachedOrderModification` (задание 10, демонстрация ловушки)

- tx1 — загрузить Order (инициализировав коллекцию `items`) и
  закрыть транзакцию (заказ detached); **вне сессии** заменить
  содержимое его коллекции в памяти (clear + новые transient-
  элементы из `intendedItems`, DTO без id) — без merge; tx2 —
  нейтивно (native-SELECT) посчитать элементы заказа в БД.
  Вернуть `Object[]{inMemorySize, dbCount}` — число элементов
  коллекции в памяти и число строк order_items в БД.

Тесты: `@SpringBootTest` (пакет `com.example.jpalab.tasks.t37`),
НЕ транзакционные: сценарные транзакции — внутри методов студента;
SQL — `SqlCapture`; реальное состояние БД (статус, total_amount,
FK) — native-SELECT через `JdbcTemplate`; фикстура каждого теста
изолирована именами товаров `T37-<NN>-…`, очистку тест делает сам
(`@AfterEach`; для `orders`/`order_items` — полная, прецедент —
тема 19, заказов в БД создают только темы 12/19/37).

## Задания

| Задание | Название | Difficulty |
|---|---|---:|
| TASK-01 | Создание Order с элементами | 1 |
| TASK-02 | Добавление нового OrderItem | 2 |
| TASK-03 | Обновление существующего OrderItem | 3 |
| TASK-04 | Удаление исчезнувшего OrderItem | 4 |
| TASK-05 | Полная синхронизация items | 5 |
| TASK-06 | Пересчёт totalAmount | 6 |
| TASK-07 | Запрет отрицательного quantity | 7 |
| TASK-08 | CANCELLED-заказ: изменение запрещено | 8 |
| TASK-09 | Атомарность: ошибка при создании | 9 |
| TASK-10 | Detached Order без merge | 10 |

## Ключевые факты стека (Hibernate 6.4.4 / Spring Boot 3.2 / H2 — проверено экспериментом)

- `persist` управляемого Order с элементами в коллекции: ровно
  1 `insert into orders` + N `insert into order_items` (родитель
  раньше детей — IDENTITY); колонка `status` = 'NEW'
  (`@Builder.Default`), `total_amount` = NULL.
- Изменение загруженной коллекции управляемого Order на месте:
  обновлённый элемент — 1 `update order_items` (id строки
  сохраняется), новый — 1 `insert into order_items`, вынутый из
  коллекции — ровно 1 `delete from order_items` (orphan); запись
  `totalAmount` — 1 `update orders`.
- `total_amount` (NUMERIC(19,2)) читается из H2 как BigDecimal;
  до первого пересчёта — NULL.
- `IllegalArgumentException`, брошенная внутри транзакции, — полный
  rollback: ни строки orders, ни строк order_items не остаётся.
- Без проверки `productId` (товара нет; элемент построен на
  прокси `em.getReference`) flush падает нарушением FK
  `order_items.product_id` (`ConstraintViolationException`, Spring
  оборачивает в `DataIntegrityViolationException`) — ничего не
  коммитится; поэтому задание 09 требует явной проверки и
  `IllegalArgumentException`.
- `setStatus(CANCELLED)` — 1 `update orders`, 0 `update order_items`.
- Замена содержимого коллекции DETACHED-заказа вне сессии: размер
  коллекции в памяти меняется, DML не выполняется, в БД изменений
  нет (merge не было).

## Границы темы

- **Тема 06 (базовый @OneToMany)**: маппинг `Order.items`
  (mappedBy, cascade, orphanRemoval) здесь — готовый фон; объект
  изучения — прикладная согласованность агрегата, а не декларация
  ассоциации.
- **Тема 24 (LAZY-коллекции)**: инициализация/поведение LAZY как
  самостоятельный объект изучения здесь отсутствуют; LAZY-коллекция
  просто загружается и изменяется внутри транзакции (24/TASK-10 —
  общий механический факт «detached-коллекция не сохраняется»;
  37/TASK-10 — тот же факт как ловушка агрегата Order, без
  «второй фазы»-исправления: тема заканчивается на понимании).
- **Тема 30 (merge и detached)**: merge/detached как общий
  жизненный цикл не изучается; detached-сценарий здесь — один
  конкретный сценарий агрегата (30/TASK-01 — скалярное поле, здесь
  — коллекция элементов заказа).
- **Тема 31 (orphanRemoval vs cascade = REMOVE)**: сравнение двух
  механизмов удаления на специальных сущностях там; здесь
  orphanRemoval — рабочий инструмент сценария (сущности
  Order/OrderItem), сравнение механизмов не ведётся.
- **Тема 36 (Collection synchronization from DTO)**: другой
  агрегат (`Order`/`OrderItem` против `Product`/`ProductItem`),
  другие DTO и методы; у темы 36 синхронизация — единственный
  объект, здесь — полная карта входов изменения агрегата +
  производная величина (totalAmount), статусная инвариантность
  (CANCELLED), инвариант quantity и атомарность создания;
  антипаттерн `setItems()` (36/TASK-10) здесь не повторяется —
  ловушка темы 37 — detached-агрегат (37/TASK-10).
- **Тема 19 (`@Transactional`: propagation и rollback)**: rollback
  как семантика транзакций там; здесь атомарность — свойство
  агрегата (создание Order + items — одна транзакционная единица),
  propagation/noRollbackFor/REQUIRES_NEW не используются.
- Без `@ManyToMany`, без second-level cache, без `@Lock`.

## Как проверять

Для каждого задания выполните команду, указанную в TASK-XX.md:

```bash
mvn -Dtest=<полное имя тестового класса>#<имя метода>
```

Тест должен пройти после корректной реализации.

## Важные ловушки
- Новый элемент без обратной ссылки (item.setOrder) и добавления в
  коллекцию управляемого заказа не сохранится.
- Нельзя пересоздавать существующие строки (id обновляемых
  сохраняется).
- Нельзя удалять элементы других заказов.
- Инварианты (quantity >= 0, статус CANCELLED) проверяются до flush.
- totalAmount — производная: пересчитывается после КАЖДОЙ
  синхронизации по оставшимся элементам.
- Создание агрегата — одна транзакция: при ошибке ни Order, ни
  элементы не сохраняются.
- Detached-агрегат без merge не сохраняется: в памяти «изменение»
  есть, в БД — нет.
