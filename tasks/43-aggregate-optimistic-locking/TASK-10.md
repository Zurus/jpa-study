# Задание 10. Ловушка: версия обновляется только у изменённой строки

- Тема: Optimistic locking для агрегата
- Difficulty: 10/10
- Что нужно сделать:
  1. Уточните сервис из задания 09: реализуйте метод
     `Map<String, Object> versionScopeTrapReport(Long orderId, Long itemId, int newQuantity, String newStatus)`
     — показать область действия версии: обновление ТОЛЬКО элемента
     не двигает версию корня, поэтому свежее обновление корня ПОСЛЕ
     обновления элемента НЕ конфликтует (ловушка: «версия корня
     защищает весь агрегат» — ложное убеждение). Сценарий:
     - **tx1**: своя транзакция — `findById` заказа,
       `order.getItems().size()`, запомнить версию корня (v0) и версию
       элемента (w0); изменить ТОЛЬКО элемент:
       `item.setQuantity(newQuantity)`; `orderRepository.save(order)`
       → COMMIT (UPDATE уходит только в `order_items`);
     - перечитать версии: корень остался v0, элемент стал w0+1;
     - **tx2**: своя транзакция — свежая загрузка корня (версия по-прежнему
       актуальна — строка `orders` не менялась),
       `setStatus(OrderStatus.valueOf(newStatus))`, `save` → COMMIT →
       конфликта НЕ возникает;
     - перечитать состояние БД и собрать отчёт.
     - отчёт:
       - `orderVersionBefore` (Long) — версия корня до (0);
       - `orderVersionAfterChildUpdate` (Long) — версия корня после
         обновления элемента (0 — НЕ изменилась);
       - `itemVersionBefore` (Long) — версия элемента до (0);
       - `itemVersionAfter` (Long) — версия элемента после (1);
       - `rootRowUpdatedOnChildChange` (Boolean) — строка `orders`
         при обновлении элемента НЕ обновлялась (false);
       - `rootUpdateAfterChildUpdate` (Boolean) — обновление корня
         после обновления элемента успешно закоммичено (true);
       - `conflictOnRootUpdate` (Boolean) — конфликта не было (false);
       - `finalStatus` (String) — статус заказа в БД (= newStatus).
  2. Иные методы не изменяйте.
- Суть: `@Version` — строковая защита, а не «версия агрегата целиком»:
  корневая версия защищает только строку `orders`. Поэтому конфликты
  тем 05/06/08/09 возникали не из-за элементов, а из-за UPDATE корня
  (пересчёт totalAmount / смена статуса).
- Тест создаёт товар и заказ с одним элементом (p1, qty=1, price=10.00,
  версии 0/0), вызывает
  `versionScopeTrapReport(orderId, itemId, 9, "CONFIRMED")` и
  проверяет отчёт (0/0, 0/1, rootRowUpdatedOnChildChange=false,
  rootUpdateAfterChildUpdate=true, conflictOnRootUpdate=false,
  finalStatus="CONFIRMED") и состояние БД: `orders.version` = 1
  (после второго обновления), `order_items.version` = 1,
  `quantity` = 9, `status` = CONFIRMED.
- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t43.TASK10Test#childOnlyUpdateDoesNotInvalidateRootVersion
```
