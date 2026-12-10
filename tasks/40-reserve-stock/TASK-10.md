# Задание 10. Капкан: блокировка без транзакции

- Тема: Пессимистичная блокировка: reserve stock
- Difficulty: 10/10
- Что нужно сделать:
  1. В сервисе добавьте метод
     `Map<String, Object> lockWithoutTxReport(Long id, int qty)` —
     демонстрация и «разминирование» капкана: попытка «забронировать»,
     НЕ открывая транзакцию:
     - попытка 1 — без транзакционного контекста (метод не
       `@Transactional`, и в этой попытке `TransactionTemplate` НЕ
       используется): прямой вызов блокирующей выборки
       `findForReserve(id)`. Стек ОТКАЗЫВАЕТСЯ ставить лок вне
       транзакции: исключение перехватывается, и в отчёт попадает его
       simple-имя. В этом стеке (проверено экспериментально): на
       границе Spring Data-репозитория —
       `InvalidDataAccessApiUsageException` (cause —
       `jakarta.persistence.TransactionRequiredException`); при
       блокирующем `EntityManager.find` — сама
       `TransactionRequiredException`. Оба имени корректны;
     - после перехвата метод читает остаток — он неизменён: без
       транзакции «резервирование» не резервирует ничего
       (`stockAfter`);
     - попытка 2 — та же операция, но правильно: в транзакции
       (логика задания 01): `properReserveSucceeded` (Boolean),
       `stockAfterProper` (Long);
     - отчёт:
       - `lockAttemptFailed` (Boolean) — лок вне транзакции отклонён
         стеком (true);
       - `exceptionName` (String) — simple-имя исключения из попытки 1
         (`InvalidDataAccessApiUsageException` или
         `TransactionRequiredException` — в зависимости от того, через
         репозиторий или `EntityManager.find` сделан вызов);
       - `stockAfter` (Long) — остаток после неудачной попытки
         (неизменён);
       - `properReserveSucceeded` (Boolean);
       - `stockAfterProper` (Long) — остаток после правильной брони.
- Стартовый код (добавить в `StockReserveService`):

```java
    /**
     * Задание 10: попытка блокирующей выборки БЕЗ транзакции
     * (отклоняется стеком), затем — та же бронь, но в транзакции.
     * Отчёт: lockAttemptFailed (Boolean) / exceptionName (String) /
     * stockAfter (Long) / properReserveSucceeded (Boolean) /
     * stockAfterProper (Long).
     */
    public Map<String, Object> lockWithoutTxReport(Long id, int qty) {
        // TODO: попытка 1 — findForReserve(id) БЕЗ TransactionTemplate,
        //       без @Transactional на методе; catch; simple-имя;
        //       чтение остатка; попытка 2 — бронь в транзакции; отчёт.
        throw new UnsupportedOperationException("TASK-10");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t40.TASK10Test#lockWithoutTransactionIsRejected
```

- Критерий приёмки:
  - тест зелёный;
  - товар с остатком 5: `lockWithoutTxReport(id, 2)` →
    `lockAttemptFailed = true`,
    `exceptionName` — `InvalidDataAccessApiUsageException` (вызов через
    Spring Data-репозиторий) либо `TransactionRequiredException`
    (вызов через `EntityManager.find`); `stockAfter = 5` (без
    транзакции ничего не зарезервировано); `properReserveSucceeded =
    true`, `stockAfterProper = 3`; в БД (native-SELECT) остаток 3.
- Капкан:
  - «раз нет транзакции, Hibernate просто сделает auto-commit, а лок
    отработает» — неверно в обоих словах: стек отказывается ставить
    лок вне транзакции (исключение, а не тихий downgrade), и
    «резервирование» без транзакционной границы не является
    резервированием: лок живёт до конца транзакции, без транзакции его
    просто не существует;
  - второе дно капкана: если «спрятать» попытку в `@Transactional` на
    методе или в `TransactionTemplate` — исключение не возникнет, и
    тест увидит `lockAttemptFailed = false`.
- Границы темы:
  - границы транзакций и их настройка — тема 19; здесь — частный
  случай для блокировок: лок всегда является частью транзакции,
  «поставить лок и забыть про транзакцию» в JPA нельзя.
- Подсказка (не решение):
  - simple-имя берите у исключения, которое реально долетело до вашего
    `catch` (у репозитория и у `EntityManager.find` они разные — см.
    условие);
  - вторая попытка — это ровно логика задания 01: ничего нового
    реализовывать не нужно.
