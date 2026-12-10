# Задание 02. Попытка зарезервировать больше, чем есть

- Тема: Пессимистичная блокировка: reserve stock
- Difficulty: 2/10
- Что нужно сделать:
  1. В сервисе из задания 01 добавьте метод
     `Map<String, Object> overReserveReport(Long id, int qty)` —
     попытка зарезервировать qty единиц, где qty БОЛЬШЕ текущего остатка:
     - та же блокирующая операция (один `TransactionTemplate`,
       `findForReserve`);
     - при «не хватает» — НЕ выбрасывать исключение и НЕ менять остаток:
       вернуть отчёт-отклонение;
     - метод возвращает отчёт:
       - `reserved` (Boolean) — false (бронь отклонена);
       - `rejected` (Boolean) — true (отказ — это результат операции,
         а не ошибка);
       - `stockAfter` (Long) — прежний, неизменённый остаток.
- Стартовый код (добавить в `StockReserveService`):

```java
    /**
     * Задание 02: попытка зарезервировать больше, чем есть.
     * Отчёт: reserved (Boolean=false) / rejected (Boolean=true) /
     * stockAfter (Long — прежний остаток, без изменений).
     */
    public Map<String, Object> overReserveReport(Long id, int qty) {
        // TODO: блокирующая выборка -> проверка остатка -> отчёт-отклонение.
        throw new UnsupportedOperationException("TASK-02");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t40.TASK02Test#overReserveIsRejectedWithoutChange
```

- Критерий приёмки:
  - тест зелёный;
  - товар с остатком 5: `overReserveReport(id, 8)` → `reserved = false`,
    `rejected = true`, `stockAfter = 5`; в БД (native-SELECT) остаток
    без изменений (5);
  - после отклонения операция жива: `reserveReport(id, 2)` (задание 01)
    → `reserved = true`, `stockAfter = 3`; в БД остаток 3.
- Границы темы:
  - механика check-then-act над заблокированной строкой введена в теме
    20/06 (там — boolean-результат); здесь — прикладной контракт отказа:
    отчёт, а не исключение, и состояние остатка после отказа.
- Подсказка (не решение):
  - отказ «недостаточно остатка» — нормальный исход операции:
    транзакция завершается без изменений, ничего откатывать не нужно;
  - проверка «остаток >= qty» — в памяти, до flush (см. задание 01).
