# Задание 09. Порядок обработки событий

- Тема: Transactional outbox
- Difficulty: 9/10
- Что нужно сделать:
  1. В сервисе `OutboxService` добавьте метод
     `Map<String, Object> orderedProcessingReport(String keyPrefix, Long productId, int count)`
     — события обрабатываются ПО ПОРЯДКУ СОЗДАНИЯ (FIFO):
     - producer: `count` заказов с событиями, каждый — в СВОЕЙ
       транзакции (как в задании 07; clientOrderId/eventId =
       keyPrefix + i, i = 1..count) — порядок создания = порядок
       возрастания id строк outbox;
     - consumer: poll-выборка PENDING-строк ОБЯЗАНА быть
       упорядоченной по возрастанию id (запрос студента: готовый
       `findByStatus` без ORDER BY не подходит — добавьте
       собственный запрос с сортировкой по id); обработка — по
       одной строке, по порядку (стандартный шаг задания 06);
     - метод фиксирует ПОСЛЕДОВАТЕЛЬНОСТЬ, в которой события
       фактически обработаны, и сверяет её с порядком создания.
     - отчёт:
       - `processedOrder` (List&lt;Long&gt;) — id outbox-строк в
         порядке их обработки (возрастание);
       - `fifoOrder` (Boolean) — processedOrder строго
         возрастает и совпадает с порядком создания (true);
       - `allProcessed` (Boolean) — все созданные строки
         PROCESSED (true);
       - `sideEffectCount` (Long) — строк журнала, созданных этим
         прогоном (count);
       - `journalOrderMatches` (Boolean) — строки журнала
         (сортировка по их id = порядок фактических вставок)
         ссылаются на заказы в том же FIFO-порядке (true).
- Стартовый код (добавить в `OutboxService`):

```java
    /**
     * Задание 09: порядок обработки событий (FIFO по id).
     * Отчёт: processedOrder (List&lt;Long&gt;), fifoOrder /
     * allProcessed / journalOrderMatches (Boolean),
     * sideEffectCount (Long).
     */
    public Map<String, Object> orderedProcessingReport(String keyPrefix,
                                                       Long productId,
                                                       int count) {
        // TODO: producer как в задании 07; consumer: собственный
        //       упорядоченный запрос (order by id) по PENDING,
        //       обработка по одной в этом порядке; фиксация
        //       processedOrder; сверка с журналом (строки журнала
        //       по возрастанию их id -> product_id); отчёт.
        throw new UnsupportedOperationException("TASK-09");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t42.TASK09Test#eventsProcessedInCreationOrder
```

- Критерий приёмки:
  - тест зелёный;
  - `orderedProcessingReport("T42-09", <id товара>, 5)` →
    `processedOrder` — 5 id в строгом возрастании (совпадает с
    `select id from outbox_events where event_id like 'T42-09-%'
    order by id`), `fifoOrder = true`, `allProcessed = true`,
    `sideEffectCount = 5`, `journalOrderMatches = true`;
  - в БД (native-SELECT) 5 строк PROCESSED; 5 строк журнала: их
    `product_id` в порядке возрастания id журнала — это заказы в
    FIFO-порядке событий.
- Смысл задания:
  - многие потребители (уведомления, индексы, учёт) требуют
    ПОРЯДОКА: событие «заказ оплачен» должно обработаться раньше
    «заказ отменён»;
  - outbox даёт порядок бесплатно: id строк = порядок создания в
    БД, poll-запрос `order by id` воспроизводит его при каждой
    выборке;
  - `journalOrderMatches` — независимое подтверждение порядка:
    строки журнала пишутся по мере обработки, их собственный id
    фиксирует фактическую последовательность доставок.
- Подсказка (не решение):
  - собственный запрос с сортировкой — обычный `@Query`/JPQL
    (`... where e.status = :status order by e.id`) или derived-метод
    `OutboxEventRepository`, например `findByStatusOrderByIdAsc`;
  - `fifoOrder` — проверка: список строго возрастает И равен
    отсортированному набору созданных id.
