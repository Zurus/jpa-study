# Задание 03. Upsert Product по внешнему ключу

- Тема: Идемпотентные операции БД
- Difficulty: 3/10
- Что нужно сделать:
  1. В сервисе `IdempotentOperationsService` добавьте метод
     `Map<String, Object> upsertProductReport(String sku, String name, String price)`
     — операция «создай или обнови по внешнему ключу» (upsert):
     - одна транзакция;
     - если строка с `externalSku = sku` СУЩЕСТВУЕТ: обновить её
       `name` и `price` значениями из payload — строка остаётся одна,
       id не меняется (updated-сторона);
     - если строки НЕТ: создать (name, price, `externalSku = sku`)
       (create-сторона).
     - Отличие от задания 01: там повтор — no-op (исходный payload
       сохраняется), здесь повтор — применение payload: финальное
       состояние зависит только от ПОСЛЕДНЕГО payload, а не от числа
       вызовов.
     - метод возвращает отчёт, а не выбрасывает исключение.
- Стартовый код (добавить в `IdempotentOperationsService`):

```java
    /**
     * Задание 03: upsert товара по внешнему ключу (создай или обнови).
     * <ul>
     *   <li>{@code created} (Boolean) — true, если это была create-сторона
     *       (строка создана);</li>
     *   <li>{@code updated} (Boolean) — true, если это была update-сторона
     *       (существующая строка обновлена); ровно один из created/updated
     *       равен true;</li>
     *   <li>{@code skuRowCount} (Long) — количество строк с этим ключом
     *       (0 или 1 — UNIQUE-ограничение);</li>
     *   <li>{@code finalName} (String) и {@code finalPrice} (BigDecimal) —
     *       итоговые значения строки после операции.</li>
     * </ul>
     */
    public Map<String, Object> upsertProductReport(String sku, String name,
                                                   String price) {
        // TODO: одна транзакция: findByExternalSku(sku) — есть ->
        //       setName/setPrice (updated=true); нет -> создать
        //       (created=true) -> свежее чтение значений -> отчёт.
        throw new UnsupportedOperationException("TASK-03");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t41.TASK03Test#upsertUpdatesExistingRowByExternalKey
```

- Критерий приёмки:
  - тест зелёный;
  - `upsertProductReport("T41-03-sku", "T41-03-a", "10.00")` →
    `created = true`, `updated = false`, `finalName = "T41-03-a"`,
    `finalPrice = 10.00`;
  - `upsertProductReport("T41-03-sku", "T41-03-b", "20.00")` →
    `created = false`, `updated = true`, `skuRowCount = 1`,
    `finalName = "T41-03-b"`, `finalPrice = 20.00`; в БД (native-SELECT)
    ОДНА строка с именем "T41-03-b" и ценой 20.00.
- Подсказка (не решение):
  - update-сторона — обычные `setName`/`setPrice` на управляемой
    сущности: Hibernate сам сгенерирует UPDATE (dirty checking);
  - `created` и `updated` должны быть взаимоисключающими: один вызов
    — ровно одна сторона;
  - payload передаётся строкой — цену переведите в `BigDecimal`
    (колонка `price` — `DECIMAL(19,2)`).
