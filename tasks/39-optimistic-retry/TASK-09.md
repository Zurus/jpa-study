# Задание 09. Конфликт при синхронизации коллекции

- Тема: Optimistic retry и идемпотентность
- Difficulty: 9/10
- Что нужно сделать:
  Добавьте в `OptimisticRetryService` метод задания: конфликт в
  попытке, которая одновременно обновляет товар (цена) и добавляет в
  его коллекцию `items` новый `ProductItem` (аргументы — id товара,
  имя элемента, новая цена). Попытка работает от устаревшей копии
  товара (v0); конкурент успевает поднять version товара в отдельной
  транзакции. Attempt откатывается ВЕГДЕ: и изменение цены, и INSERT
  строки элемента (проверьте счётчик строк `product_items` сразу
  после отката — 0). Retry заново загружает товар и заново добавляет
  элемент (повторный INSERT, а не «возврат» откатившегося). Итог:
  одна строка элемента с нужным именем, цена целевая, version = 2
  (конкурент + retry). Метод возвращает отчёт.
- Стартовый код:

```java
    /**
     * Версионный конфликт при изменении товара + вставке элемента коллекции:
     * <ul>
     *   <li>{@code conflictSeen} (Boolean) — первая попытка
     *       завершилась версионным конфликтом;</li>
     *   <li>{@code itemsAfterFirstAttempt} (Long) — строк
     *       product_items у товара сразу после отката attempt
     *       (INSERT откатился: 0);</li>
     *   <li>{@code itemsAfterRetry} (Long) — строк элемента после
     *       успешного retry (1);</li>
     *   <li>{@code priceApplied} (Boolean) — цена применена после
     *       retry;</li>
     *   <li>{@code finalVersion} (Long) — версия товара: конкурент
     *       (v0 -> v1) + retry (v1 -> v2).</li>
     * </ul>
     */
    public Map<String, Object> collectionSyncConflictReport(Long id,
                                                            String itemName,
                                                            BigDecimal price) {
        // TODO: 1) копия товара v0; 2) конкурент: своя tx — повышение
        //       version; 3) attempt 1: одна tx — цена + новый
        //       ProductItem в items + save -> conflict, откат;
        //       подсчитать строки product_items (0);
        //       4) retry: fresh load -> цена + элемент -> commit;
        //       подсчитать строки (1); отчёт.
        throw new UnsupportedOperationException("TASK-09");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t39.TASK09Test#collectionConflictRollsBackInsertedItems
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт: `conflictSeen = true`, `itemsAfterFirstAttempt = 0`,
    `itemsAfterRetry = 1`, `priceApplied = true`, `finalVersion = 2`;
  - в БД (native-SELECT) ровно одна строка `product_items` у товара
    (имя = переданное), `price` целевая, `version = 2`.
- Подсказка (не решение):
  - вставка элемента и UPDATE товара — одна транзакционная единица:
    откат «возвращает» и INSERT, поэтому retry должен создать элемент
    заново (у IDENTITY-ключа откатившийся id больше не «ваш»);
  - связь «элемент принадлежит товару» задайте через коллекцию
    управляемого товара или обратной ссылкой — иначе INSERT уйдёт без
    `product_id`.
