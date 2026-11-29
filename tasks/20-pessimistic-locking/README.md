# Тема 20. Пессимистичная блокировка

Явные строковые блокировки уровня базы данных через JPA: аннотация `@Lock`
с уровнями `LockModeType.PESSIMISTIC_WRITE` / `LockModeType.PESSIMISTIC_READ`
в репозиторийных запросах, SQL `SELECT ... FOR UPDATE`, поведение
конкурентных транзакций (кто кого ждёт), таймаут блокировки в этом стеке,
deadlock и его разрешение, сравнение с оптимистичной блокировкой
(тема 12) — без использования `@Version` как средства решения.

## Что в теме

- первый блокирующий поиск: `PESSIMISTIC_WRITE` держит строку до конца
  транзакции, конкурентный блокирующий поиск той же строки ждёт;
- `PESSIMISTIC_READ`: ожидает незакоммиченную запись и после commit
  видит новое значение;
- доказательство режима: `Session.getLockMode(entity)` внутри
  транзакции (PESSIMISTIC_WRITE / PESSIMISTIC_READ / OPTIMISTIC-контроль);
- таймаут блокировки: встроенный DEFAULT_LOCK_TIMEOUT H2 (~2 c), ошибка
  50200, `JpaSystemException` на границе Spring;
- область блокировки: строковая — другая строка не блокируется;
- резервирование склада: check-then-act под блокировкой, без
  «перепродажи» последней единицы;
- deadlock: противоположный порядок блокировок, H2 жертвует одной из
  транзакций (`CannotAcquireLockException`, SQLState 40001);
- особенность стека: в H2 `PESSIMISTIC_READ` тоже эксклюзивен — второе
  блокирующее чтение той же строки ждёт commit первого;
- контраст с оптимистичным подходом: наивный конкурентный апдейт теряет
  запись (версия ловит гонку постфактум), заблокированный — сериализован;
- перенос между двумя строками: устойчивый порядок блокировок
  (возрастание id) исключает deadlock при параллельных переносах.

## Важные факты стека (проверены экспериментально)

- Диалект H2 в Hibernate 6.4 генерирует `SELECT ... FOR UPDATE` и для
  `PESSIMISTIC_WRITE`, и для `PESSIMISTIC_READ` (у H2 нет `FOR SHARE`) —
  в этом стеке «чтение с блокировкой» ведёт себя как эксклюзивная
  блокировка (задание 08).
- `@Lock` Spring Data JPA 3.2 имеет только атрибут `value` — таймаута
  нет; диалект H2 не генерирует `NOWAIT`/`WAIT` (`supportsNoWait() = false`
  в `Dialect`). Таймаут блокировки даёт сама H2: DEFAULT_LOCK_TIMEOUT,
  суммарно ~2 c, ошибка SQLState `HYT00` / code `50200`
  («Timeout trying to lock table»).
- После такой ошибки HikariCP помечает соединение сломанным, rollback
  не удаётся, и вызывающий видит `JpaSystemException: Unable to rollback
  against JDBC Connection`, а не «чистое» исключение блокировки
  (задание 04).
- H2 определяет циклы ожидания (SQLState `40001`) и откатывает одну из
  транзакций — какую, решает H2; на границе Spring это
  `org.springframework.dao.CannotAcquireLockException` (задания 07, 10).
- Блокировка снимается только на commit/rollback транзакции, которая её
  взяла (не в конце метода).
- `Product` имеет `@Version` (тема 12) — он остаётся в сущности, но в
  этой теме не является средством решения; в задании 09 показано, что
  наивный конкурентный апдейт без блокировки падает на версии и теряет
  изменение, а заблокированный — записывает оба.
- `Session.getLockMode(entity)` в Hibernate 6.4 возвращает
  `jakarta.persistence.LockModeType`.

## Стартовый код (уже в проекте)

- сервис-скелет `com.example.jpalab.service.ProductService`
  (бин `productService`): существующие методы не трогайте, новые
  добавляйте в этот же класс;
- `com.example.jpalab.repository.ProductRepository` (JpaRepository +
  JpaSpecificationExecutor + findByCategory + ProductSummary) —
  блокирующие методы студент добавляет сюда;
- сущности `Product`, `Category` и остальные репозитории — как в
  предыдущих темах;
- автоконфигурированный `PlatformTransactionManager`
  (`JpaTransactionManager`), H2, уровень изоляции READ COMMITTED.

Создаёт студент (артефакты заданий):

- `ProductRepository#findByNamePessimisticWrite(String)` — задание 01;
- `ProductRepository#findByNamePessimisticRead(String)` — задание 02;
- задания 03–05 и 08 используют методы заданий 01–02 — отдельные
  артефакты не нужны;
- `ProductService#reserveStock(Long, int)` — задание 06;
- `ProductService#lockProduct(Long)` — задание 07;
- `ProductService#adjustStockLocked(Long, int)` — задание 09;
- `ProductService#transferStockLocked(Long, Long, int)` — задание 10.

## Тесты

Все тесты темы — `@SpringBootTest` и НЕ транзакционные: реальные
транзакции в тестах открываются только через `TransactionTemplate`
(создаётся из автоинжектнутого `PlatformTransactionManager`) — это и
есть конкурентные участники сценариев. Проверка результатов —
фактическое состояние БД (нативные SELECT) и поведение конкурентных
потоков (ожидание/неожидание), а не состояние сессии.

## Границы темы

- Только `@Lock` / `LockModeType.PESSIMISTIC_*`, строковые блокировки,
  конкурентный доступ, таймаут блокировки, deadlock, сравнение с
  оптимистичной блокировкой.
- `@Version` не используется как средство решения (тема 12);
  propagation/rollback — тема 19 (в тестах используется только как
  граница транзакций); flush/ActionQueue — не тема этого курса;
  уровни изоляции (у H2 только READ COMMITTED) и кэши — вне темы.

## Задания

| # | Файл | Артефакт | Сложность |
|---|------|----------|-----------|
| 01 | [TASK-01.md](TASK-01.md) | `findByNamePessimisticWrite` — первая строковая блокировка | 1 |
| 02 | [TASK-02.md](TASK-02.md) | `findByNamePessimisticRead` — ожидание незакоммиченной записи | 2 |
| 03 | [TASK-03.md](TASK-03.md) | режимы блокировки в сессии: `getLockMode` | 3 |
| 04 | [TASK-04.md](TASK-04.md) | таймаут блокировки в этом стеке (H2) | 4 |
| 05 | [TASK-05.md](TASK-05.md) | область строковой блокировки: другие строки не блокируются | 5 |
| 06 | [TASK-06.md](TASK-06.md) | `reserveStock` — без перепродажи | 6 |
| 07 | [TASK-07.md](TASK-07.md) | `lockProduct` — deadlock в противоположном порядке | 7 |
| 08 | [TASK-08.md](TASK-08.md) | `PESSIMISTIC_READ` в H2 блокирует второе `PESSIMISTIC_READ` | 8 |
| 09 | [TASK-09.md](TASK-09.md) | `adjustStockLocked` — контраст с оптимистичным апдейтом | 9 |
| 10 | [TASK-10.md](TASK-10.md) | `transferStockLocked` — устойчивый порядок блокировок | 10 |

Проверка каждого задания — точная команда в его файле.

Вся тема: `mvn -Dtest="com.example.jpalab.tasks.t20.TASK*Test"`.
