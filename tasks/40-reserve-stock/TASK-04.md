# Задание 04. PESSIMISTIC_WRITE в момент резервирования

- Тема: Пессимистичная блокировка: reserve stock
- Difficulty: 4/10
- Что нужно сделать:
  1. В сервисе добавьте метод
     `Map<String, Object> reserveWriteFormReport(Long id, int qty)` —
     то же резервирование, что в задании 01, с ТРЕБОВАНИЕМ К ФОРМЕ:
     строка товара в транзакции брони должна читаться блокирующей
     выборкой (PESSIMISTIC_WRITE — через `findForReserve` либо
     `EntityManager.find(id, PESSIMISTIC_WRITE)`), а не обычным
     `findById` + save.
  2. Метод выполняется в вызывающем потоке (без своих потоков) —
     транзакция брони должна «просветиться» в SQL-журнале вызывающего
     потока.
  3. Отчёт: `reserved` (Boolean), `stockAfter` (Long) — как в задании 01.
- Стартовый код (добавить в `StockReserveService`):

```java
    /**
     * Задание 04: резервирование, читающее строку блокирующей
     * выборкой (SELECT ... for update). Отчёт: reserved (Boolean),
     * stockAfter (Long).
     */
    public Map<String, Object> reserveWriteFormReport(Long id, int qty) {
        // TODO: как задание 01, но строка — только из findForReserve
        //       (PESSIMISTIC_WRITE); без своих потоков.
        throw new UnsupportedOperationException("TASK-04");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t40.TASK04Test#reserveUsesSelectForUpdate
```

- Критерий приёмки:
  - тест зелёный;
  - товар с остатком 5: `reserveWriteFormReport(id, 2)` →
    `reserved = true`, `stockAfter = 3`; в БД (native-SELECT) остаток 3;
  - в SQL, перехваченном тестом (SqlCapture, тема 25), есть запрос,
    содержащий (без учёта регистра) `for update` — Hibernate дописывает
    режим блокировки прямо в строку запроса:
    `select ... from products p1_0 where p1_0.id=? for update`
    (проверено экспериментально в этом окружении).
- Границы темы:
  - базовый факт блокирующей выборки (по имени, `getLockMode`) введён в
    теме 20/01–03; здесь — требование к ФОРМЕ запроса прикладной
    операции: бронь обязана читать строку через FOR UPDATE, а не
    «просто обновлять».
- Подсказка (не решение):
  - тест «вооружает» SqlCapture только на своём потоке — если ваш метод
    спрячет транзакцию брони в свой поток, журнал будет пустым и тест
    красный (здесь потоки запрещены — см. пункт 2);
  - обычный `findById` + `save` поведёт себя одинаково в одном потоке —
    различает его только форма SQL.
