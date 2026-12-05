# Тема 32: @Transactional: self-invocation

## Что изучаем
- **`@Transactional` — не «клеймо» на теле метода, а AOP-интерцептор.**
  Spring оборачивает бин в прокси; транзакцию открывает, коммитит и
  откатывает **прокси**, а не метод. Поэтому `@Transactional` работает
  только когда вызов **проходит через прокси**.
- **Внешний вызов** (тест или другой бин → прокси): транзакция
  создаётся. Внутри метода
  `TransactionSynchronizationManager.isActualTransactionActive()` —
  `true`.
- **Self-invocation** — вызов `@Transactional`-метода из другого метода
  **того же класса** через `this`: вызов идёт «в лоб», прокси обойдён,
  аннотация **игнорируется**, транзакции нет. Видимые следствия:
  `isActualTransactionActive()` — `false`, а `em.persist` без
  транзакции бросает `TransactionRequiredException`.
- **`@Transactional` на private-методе**: CGLIB-прокси не может
  переопределить private-метод — аннотация на него не распространяется
  даже при внешнем вызове; стандартным способом транзакция не
  создаётся.
- **Как вызывать «самого себя» через прокси**: самовнедрение бина —
  `@Autowired @Lazy SelfInvocationService self` — и вызов
  `self.метод(...)`. Через `self` аннотация применяется так же, как при
  внешнем вызове.
- **Propagation через призму прокси**:
  - `REQUIRED` (дефолт): внутри уже открытой транзакции метод
    **присоединяется** к ней — собственной границы не создаёт, его
    работа умирает вместе с внешней;
  - `REQUIRES_NEW`: метод всегда работает в **собственной физической
    транзакции** (внешняя приостанавливается) — его commit переживает
    rollback внешней.
- **Правила rollback по типу исключения** (решает прокси при выходе из
  метода): unchecked (`RuntimeException`/`Error`) — откат; checked —
  по умолчанию **не** откат (коммит); `rollbackFor` перевешивает
  дефолт и откатывает и по checked.
- **Ловушка self-invocation**: «изолированный» `REQUIRES_NEW`-метод,
  вызванный через `this`, молча деградирует до «работает внутри
  внешней» — отдельной транзакции не было никогда, и при сбое внешней
  «изолированная» работа откатывается вместе с ней. Никакого
  исключения или лог-предупреждения — только потерянные гарантии.
- **Инструмент наблюдения**:
  `TransactionSynchronizationManager.isActualTransactionActive()` /
  `isSynchronizationActive()` внутри метода + фактическое состояние БД
  и перехваченный SQL снаружи.

## Отличие от темы 19 (транзакции: propagation и rollback)
- Тема 19 изучала **семантику** propagation/rollback на бизнес-методах
  `ProductService`, где внешнюю транзакцию открывал сам тест
  (`TransactionTemplate`) — объект изучения: что коммитится, что
  откатывается.
- Здесь объект изучения — **механизм AOP-прокси**: как вызов достигает
  (или обходит) транзакционный интерцептор (`this` vs `self`-прокси,
  private-методы), и та же семантика propagation/rollback
  **наблюдается изнутри бина** флагом
  `isActualTransactionActive()` и по судьбе строк.

## Контракт реализации (общий для всех 10 заданий)
- Пакет и класс: `com.example.jpalab.service.SelfInvocationService` —
  студент создаёт его в `src/main/java` (имя бина — строго
  `selfInvocationService`), `@Service`.
- Поля:
  - `@PersistenceContext EntityManager em`;
  - `@Autowired @Lazy SelfInvocationService self` — самовнедрённый
    прокси для вызовов `@Transactional`-методов этого же класса через
    прокси (нужен в заданиях 03, 05, 06, 10).
- Транзакции — **декларативные** `@Transactional` на методах (тема
  про декоративную аннотацию и её прокси; `TransactionTemplate` внутри
  методов не используется).
- Все persist — сущность `Category` (таблица `categories`), имя
  передаётся параметром; `em.persist` + `em.flush`.
- Методы возвращают отчёт `Object[]` (состав — в файле задания) либо
  выбрасывают исключение (в файле задания указано какое); флаги
  транзакции — `TransactionSynchronizationManager` **внутри метода**.
- Задания кумулятивные: каждое добавляет в `SelfInvocationService`
  один (или несколько) методов.
- Тесты: `@SpringBootTest` (пакет `com.example.jpalab.tasks.t32`), НЕ
  транзакционные; где нужна внешняя транзакция — тест открывает её сам
  через `TransactionTemplate` из автоинжектнутого
  `PlatformTransactionManager`; SQL — `SqlCapture`; состояние БД —
  native-SELECT (`JdbcTemplate`); очистка — `@AfterEach`.

## Задания
| # | Файл | Название | Сложность |
|---|------|----------|-----------|
| 1 | TASK-01.md | @Transactional на public-методе: транзакция создаётся | 1 |
| 2 | TASK-02.md | Self-invocation: this.вызов — транзакция не создаётся | 2 |
| 3 | TASK-03.md | Внешний (через прокси) вызов: транзакция создаётся | 3 |
| 4 | TASK-04.md | @Transactional на private-методе: транзакция не создаётся | 4 |
| 5 | TASK-05.md | Propagation.REQUIRED: присоединение к существующей | 5 |
| 6 | TASK-06.md | Propagation.REQUIRES_NEW: создание новой транзакции | 6 |
| 7 | TASK-07.md | RuntimeException внутри @Transactional: rollback | 7 |
| 8 | TASK-08.md | Checked-исключение: по умолчанию НЕ откат (коммит) | 8 |
| 9 | TASK-09.md | rollbackFor: откат по checked-исключению | 9 |
| 10 | TASK-10.md | Ловушка: self-invocation и потеря REQUIRES_NEW-транзакции | 10 |

## Ключевые факты стека (Hibernate 6.4.4 / Spring Boot 3.2 / H2 — проверены экспериментально)
- Внешний вызов @Transactional public-метода через прокси: внутри
  `isActualTransactionActive()` — `true`, `isSynchronizationActive()` —
  `true`; persist+flush даёт ровно один `insert into categories`; после
  возврата вызова в потоке вызывающего транзакции нет (прокси её
  закрыл commit'ом), строка в БД.
- `this.метод()` (self-invocation) при отсутствии внешней
  транзакции: `isActualTransactionActive()` — `false`, `em.persist`
  бросает `jakarta.persistence.TransactionRequiredException` (simple
  name `TransactionRequiredException`), SQL не выполняется, строки в
  БД нет.
- `@Transactional` на private-методе: то же самое — CGLIB-прокси не
  перехватывает private-метод, аннотация не применяется.
- Самовнедрение `@Autowired @Lazy` + `self.метод(...)`: поведение
  идентично внешнему вызову — транзакция создаётся, persist проходит.
- `REQUIRED` внутри открытой транзакции вызывающего: присоединяется —
  собственный commit не происходит; при rollback внешней
  транзакции (`setRollbackOnly`) «внутренняя» строка откатывается
  вместе с ней.
- `REQUIRES_NEW` внутри открытой транзакции вызывающего: открывается
  **новая физическая транзакция** (внешняя на паузе); commit внутренней
  по возврату метода **переживает** последующий rollback внешней —
  строка остаётся в БД.
- `RuntimeException` после persist+flush: INSERT в SQL присутствует
  (DML ушёл до исключения), но прокси откатывает транзакцию — строки
  в БД нет; исключение транслируется наружу.
- Checked-исключение (стандартная `@Transactional` без атрибутов):
  прокси НЕ откатывает — транзакция **закоммичена**, строка в БД есть;
  исключение транслируется наружу.
- `rollbackFor = Exception.class` + checked-исключение: прокси
  откатывает — INSERT в SQL есть, строки в БД нет.
- Ловушка: `this.innerRequiresNew(...)` (REQUIRES_NEW обойдён) внутри
  внешней @Transactional-транзакции; сбой внешней: оба INSERT
  присутствуют в SQL, но в БД **обе** строки откатились — «изолированная»
  строка не пережила rollback, потому что своей транзакции у неё не
  было.
- Рефлексия (`TaskTestSupport.invoke`) RuntimeException/Error
  транслирует как есть, а checked-исключение оборачивает в
  `AssertionError` (исключение — в `getCause()`).

## Границы темы
- Не дублируем тему 19 (транзакции: propagation и rollback): там —
  семантика на бизнес-методах при внешней транзакции из теста; здесь —
  **механизм AOP-прокси** (this vs self-прокси, private,
  самовнедрение) и observation изнутри бина.
- Не дублируем тему 11 (жизненный цикл): здесь объект изучения —
  граница транзакции, а не состояния сущности.
- Не дублируем тему 25 (flush/ActionQueue): числа INSERT в SQL —
  сопутствующая проверка, порядок DML не изучается.
- Без `@Lock`, без уровней изоляции, без `noRollbackFor`/`MANDATORY`/
  `NESTED` (темы 19/22).
