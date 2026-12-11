# Задание 08. Bulk update и @Version: версия не в курсе о bulk

- Тема: Batch update и массовые операции
- Difficulty: 8/10
- Что нужно сделать:
  1. В сервисе `ProductBatchService` реализуйте метод
     `Map<String, Object> versionAfterBulk(String prefix, int perRowCount)`
     — аудит версионных колонок ЦЕЛОЙ партии: bulk, а затем построчные
     обновления:
     - tx#1: bulk UPDATE `batchRepository.repriceBatch(prefix, 200.00)`;
       затем native-SELECT'ом (в той же транзакции, `order by id`)
       прочитайте `version` всех строк партии;
     - tx#2: для первых `perRowCount` товаров партии (по возрастанию
       id; id — из native-SELECT `select id from products where name
       like ? order by id`) сделайте СВЕЖУЮ загрузку
       (`productRepository.findById`), измените `stockQuantity`
       (+1) и сохраните построчно;
     - tx#3: native-SELECT'ом перечитайте `version` всех строк партии
       (`order by id`).
     - отчёт:
       - `bulkAffected` (Integer) — строки, затронутые bulk (5);
       - `versionsAfterBulk` (List<Long>) — версии после bulk, до
         построчных (все 0);
       - `perRowUpdated` (Integer) — число построчных обновлений
         (`perRowCount`);
       - `versionsAfterPerRow` (List<Long>) — версии после
         построчных (у первых `perRowCount` — 1, у остальных — 0);
       - `versionBumpsFromBulk` (Long) — на сколько строк bulk сдвинул
         version (0);
       - `versionBumpsFromPerRow` (Long) — на сколько строк сдвинули
         version построчные обновления (`perRowCount`).
- Суть: bulk-запрос не знает о `@Version` и колонку не трогает —
  5 строк изменились, а версии остались 0. Последствия для batch:
  построчный UPDATE после bulk проходит по СТАРОМУ (ещё совпадающему)
  guard'у версии — без ложного конфликта, но счётчик версий
  «недоучитывает» реальные изменения строки (2 изменения → version 1).
- Тест создаёт 5 товаров `T44-08-P1..P5` (цена 100.00, остаток 1,
  ACTIVE), вызывает `versionAfterBulk("T44-08-%", 2)` и проверяет
  отчёт (5, [0,0,0,0,0], 2, [1,1,0,0,0], 0, 2); в БД: все цены 200.00,
  остатки первых двух (по id) = 2, остальных = 1; версии — 2 строки
  с 1 и 3 строки с 0; в SQL-логе вокруг вызова: 3 `update products`,
  из них с version-guard'ом (`... and version = ?`) ровно 2.
- Стартовый код (добавить в `ProductBatchService`):

```java
    /**
     * Задание 08: bulk и @Version на партии. Отчёт: bulkAffected /
     * versionsAfterBulk / perRowUpdated / versionsAfterPerRow /
     * versionBumpsFromBulk / versionBumpsFromPerRow.
     */
    public Map<String, Object> versionAfterBulk(String prefix, int perRowCount) {
        // TODO: tx#1 bulk + native-версии; tx#2 perRowCount свежих
        //       findById + stockQuantity+1 + save; tx#3 native-версии;
        //       отчёт.
        throw new UnsupportedOperationException("TASK-08");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t44.TASK08Test#bulkUpdateLeavesVersionColumnUntouched
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт: `bulkAffected` = 5, `versionsAfterBulk` = [0,0,0,0,0],
    `perRowUpdated` = 2, `versionsAfterPerRow` = [1,1,0,0,0],
    `versionBumpsFromBulk` = 0, `versionBumpsFromPerRow` = 2;
  - в БД: версии 2 строки = 1 (у них же остаток 2), 3 строки = 0
    (остаток 1); все цены 200.00;
  - в SQL-логе: 3 `update products`, с version-guard'ом — ровно 2
    (bulk-guard'а не имеет).
- Подсказка (не решение):
  построчные обновления делайте со СВЕЖЕЙ загрузкой в своей
  транзакции после bulk — тогда guard'ы используют версию, которую
  bulk не трогал, и конфликта не будет.
