# Задание 02. @Version на OrderItem

- Тема: Optimistic locking для агрегата
- Difficulty: 2/10
- Что нужно сделать:
  1. Уточните сервис из задания 01: реализуйте метод
     `Map<String, Object> itemVersionReport(Long itemId, int newQuantity)`
     — обновление СТРОКИ ЭЛЕМЕНТА (не корня) в одной транзакции с
     фиксацией версий:
     - в одной транзакции: `orderItemRepository.findById(itemId)`,
       запомнить `version` элемента (до) и `version` его корня `Order`
       (до), `setQuantity(newQuantity)`, `orderItemRepository.save(item)`
       → COMMIT;
     - после коммита перечитать версии строки `order_items` и строки
       `orders` (новое чтение) и собрать отчёт.
     - отчёт:
       - `versionBefore` (Long) — версия элемента до обновления (0);
       - `versionAfter` (Long) — версия элемента после коммита (1);
       - `incremented` (Boolean) — версия элемента выросла ровно на 1 (true);
       - `quantityChanged` (Boolean) — quantity в БД стал newQuantity (true);
       - `rootVersionBefore` (Long) — версия корня до (0);
       - `rootVersionAfter` (Long) — версия корня после (0);
       - `rootUnchanged` (Boolean) — обновление элемента НЕ поменяло
         версию корня (true).
  2. Иные методы не изменяйте.
- Суть: у `OrderItem` СВОЯ версионная колонка (`order_items.version`) —
  она двигается независимо от `orders.version` (глубинный вариант этой
  области действия — задание 10).
- Тест создаёт товар, заказ с одним элементом (qty=2, версии 0/0),
  вызывает `itemVersionReport(itemId, 3)` и проверяет отчёт
  (0 → 1, incremented, quantityChanged, root 0 → 0, rootUnchanged) и
  состояние БД: `quantity` = 3, `order_items.version` = 1,
  `orders.version` = 0.
- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t43.TASK02Test#itemVersionIncrementsIndependentlyOfRoot
```
