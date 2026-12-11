# Тема 43. Optimistic locking для агрегата

Задачи по теме 43 — «optimistic locking для агрегата: @Version на
Order, @Version на OrderItem, конфликт внутри агрегата, версионные
номера строки, конфликт при добавлении/удалении items, изменение
totalAmount, атомарность, ловушка «версия обновляется только у
изменённой строки»».

## Суть темы

Базовый `@Version` для ОДНОЙ строки вы уже изучили в теме 12
(`Product`). Здесь тот же механизм применяется к агрегату из ДВУХ
таблиц: корню `Order` и строкам `OrderItem` — у КАЖДОЙ сущности
своя версионная колонка (стартовый код темы: `orders.version` и
`order_items.version`).

Ключевые свойства, которые фиксируют задания:

- версия защищает СОБСТВЕННУЮ строку: UPDATE этой строки с
  устаревшим (stale) номером версии отклоняется БД, JPA/Spring
  преобразуют ошибку в `ObjectOptimisticLockingFailureException`
  (подтип `org.springframework.dao.OptimisticLockingFailureException`),
  и ВЕСЬ транзакционный блок откатывается — частичных изменений
  агрегата в БД не остаётся (задания 03–08);
- версия инкрементируется ТОЛЬКО у обновляемой строки: обновление
  элемента заказа не трогает строку `orders` и не двигает её версию
  (задание 10);
- добавить/удалить элемент через коллекцию корня — это INSERT/DELETE
  строк `order_items`, и САМО ПО СЕБЕ это строку `orders` НЕ
  обновляет. Поэтому «конфликт при добавлении/удалении/синхронизации»
  возникает тогда, когда операция лоузера дополнительно пачкает
  корень (пересчёт `totalAmount` — конвенция тем 36/37): устаревший
  UPDATE корня со stale-версией отклоняется, и откатывает ВМЕСТЕ с
  ним INSERT/DELETE элементов (задания 05, 06, 08, 09).

Конкурентные сценарии моделируются детерминированно, без потоков —
тремя отдельными транзакциями `TransactionTemplate` (тот же паттерн,
что и в теме 39):

1. **L (stale-снапшот)** — своя транзакция: `findById` + инициализация
   LAZY-коллекции (`order.getItems().size()`) → агрегат детэч,
   версия v0;
2. **W (выигравшая)** — своя транзакция: свежая загрузка, изменение,
   `save` → COMMIT (v0 → v0+1);
3. **C (проигравшая)** — своя транзакция: `orderRepository.save(детэч)`
   → merge → UPDATE со stale-версией → COMMIT →
   `ObjectOptimisticLockingFailureException`; отчёт — имя исключения +
   фактическое состояние БД (проигравшие изменения отсутствуют).

Важные факты (проверены):

- stale-агрегат загружать нужно `findById`, а НЕ `getReferenceById`:
  прокси вне сессии падает `LazyInitializationException` при
  обращении к полям;
- LAZY-коллекция `items` должна быть инициализирована ВНУТРИ
  транзакции загрузки: изменение коллекции детэч-агрегата вне сессии
  тоже падает `LazyInitializationException`;
- исключение всплывает на ГРАНИЦЕ `TransactionTemplate.execute`
  (коммит), а не внутри лямбды — ловить нужно вокруг `tx.execute`;
- `save` на сущности с непустым id = merge.

## Границы темы

- **Тема 12** — базовая механика `@Version` на одиночной строке
  (`Product`): здесь `@Version` — известный инструмент, а предмет —
  его поведение на агрегате (конфликт, атомарность, область действия
  версии). Повторно механику «version +1 при UPDATE» как отдельное
  явление не изучаем.
- **Тема 39** — optimistic retry: повторная попытка после конфликта,
  `idempotency_records`, replay. Здесь loser НЕ ретраится: конфликт
  детектируется, фиксируется в отчёте и остаётся конфликтом.
- **Тема 40** — пессимистичная блокировка (`SELECT ... FOR UPDATE`):
  в этой теме блокировок нет вообще, защита — только оптимистичная.
- **Темы 36/37** — механика синхронизации коллекции (diff по id:
  created/updated/deleted) и пересчёт `totalAmount`. В задании 09 diff
  нужен как строительный блок (минимальный, внутри метода), но
  ПРЕДМЕТ задания — конфликт версии корня при синхронизации и полный
  откат diff, а не алгоритм diff.

## Стартовый код (инфраструктура темы, НЕ решение)

- `Order` — добавлено поле
  `@Version @Column(name = "version") private Long version;`
  (колонка `orders.version`; INSERT → 0, UPDATE строки → +1);
- `OrderItem` — добавлено поле
  `@Version @Column(name = "version") private Long version;`
  (колонка `order_items.version`; то же поведение);
- остальное (`Order`, `OrderItem`, `OrderStatus`, репозитории,
  `OrderItemDto`) — существующий стартовый код.

Решение (методы сервиса) НЕ написано — все 10 тестов темы красные.

## Артефакт студента

`com.example.jpalab.service.OrderVersionService` —
`@Service("orderVersionService")`, конструктор: `OrderRepository`,
`OrderItemRepository`, `ProductRepository`, `PlatformTransactionManager`
(из него — `TransactionTemplate`). Десять накопительных методов
(каждый возвращает `Map<String, Object>`-отчёт; стартовый код — в
TASK-01.md):

1. `orderVersionReport(Long orderId, String newStatus)`;
2. `itemVersionReport(Long itemId, int newQuantity)`;
3. `orderUpdateConflictReport(Long orderId, String winnerStatus, String staleStatus)`;
4. `itemUpdateConflictReport(Long itemId, int winnerQty, int staleQty)`;
5. `addItemConflictReport(Long orderId, Long productId, int quantity, String price, String winnerStatus)`;
6. `removeItemConflictReport(Long orderId, String winnerStatus)`;
7. `totalAmountConflictReport(Long orderId, String winnerTotal, String staleTotal)`;
8. `atomicityReport(Long orderId, Long productId, int quantity, String price, String winnerStatus, String staleTotal)`;
9. `concurrentSyncReport(Long orderId, List<OrderItemDto> syncA, List<OrderItemDto> syncB)`;
10. `versionScopeTrapReport(Long orderId, Long itemId, int newQuantity, String newStatus)`.

## Задания

| # | Файл | Направление | Difficulty |
|---|------|-------------|------------|
| 01 | TASK-01.md | @Version на Order: обновление корня инкрементирует версию | 1/10 |
| 02 | TASK-02.md | @Version на OrderItem: своя версия строки элемента | 2/10 |
| 03 | TASK-03.md | Конфликт при одновременном обновлении Order | 3/10 |
| 04 | TASK-04.md | Конфликт при одновременном обновлении OrderItem | 4/10 |
| 05 | TASK-05.md | Конфликт при добавлении OrderItem (INSERT откатывается) | 5/10 |
| 06 | TASK-06.md | Конфликт при удалении OrderItem (DELETE откатывается) | 6/10 |
| 07 | TASK-07.md | Конфликт при изменении totalAmount | 7/10 |
| 08 | TASK-08.md | Атомарность: два эффекта в одном конфликте откатываются вместе | 8/10 |
| 09 | TASK-09.md | Конфликт при синхронизации коллекции (diff лоузера откатывается целиком) | 9/10 |
| 10 | TASK-10.md | Ловушка: версия обновляется только у изменённой строки | 10/10 |
