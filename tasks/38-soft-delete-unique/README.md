# Тема 38. Soft delete и уникальные ограничения

## О теме

Тема 27 показала механику soft delete (`@SQLDelete`/`@Where`). Тема 38
разбирает главный ПРАКТИЧЕСКИЙ риск этого приёма: **уникальные
ограничения не знают про soft delete**. UNIQUE-констрейнт проверяет
физические строки таблицы — флаг `deleted` для него не существует, и
«удалённая» запись по-прежнему занимает своё уникальное значение
(email, username, уникальный внешний ключ).

Объект изучения — пользователь с двумя уникальными колонками:

- `User` (таблица `users`, стартовый код): `id` (IDENTITY),
  `email` (UNIQUE, **nullable** — альтернативная стратегия уникальности
  опирается на то, что NULL не конфликтуют между собой в
  UNIQUE-колонке), `username` (UNIQUE, NOT NULL — NULL-стратегия
  неприменима), `deleted` (флаг). Аннотаций `@SQLDelete`/`@Where` на
  сущности НЕТ: soft delete выполняется явно, сервисом студента,
  UPDATE флага (повторять механику аннотаций темы 27 не нужно).
- `UserSubscription` (таблица `user_subscriptions`, стартовый код):
  `id`, `user` (`@ManyToOne`, FK `user_id` **UNIQUE** — не более одной
  подписки на пользователя), `plan`.

Ключевые свойства, которые разбирает тема:

- **soft-deleted User остаётся в БД** — это UPDATE `deleted = true`,
  физическая строка (и её уникальные значения) на месте.
- **повторное использование значения заблокировано**: новый User с
  тем же email после soft delete получить нарушение UNIQUE — «пустое»
  по мнению приложения значение на самом деле занято.
- **обычный UNIQUE покрывает все физические строки**: дубль email
  блокируется и среди активных записей, и против удалённой — у
  БД нет понятия «уникальность только среди активных».
- **поиск «только активные» — ответственность приложения**: без
  `@Where` finder по email видит и удалённые строки.
- **restore — UPDATE в обратную сторону**: та же строка, тот же id;
  но если email уже занят активным пользователем, возвращать его
  нельзя — конфликт.
- **альтернативные стратегии уникальности «среди активных»**:
  - email (nullable): при soft delete обнуляется (NULL) — значение
    освобождается, NULL не конфликтуют в UNIQUE;
  - username (NOT NULL): заменяется уникальным «надгробием»
    (tombstone, завязанным на строку).
- **уникальный FK переживает soft delete родителя**: строка-родитель
  не стёрта, чужие ссылки (подписки) остаются валидными; новый
  пользователь с тем же email получает свою запись — конфликт
  «уникального FK» нет, т.к. родительские id разные.
- **ловушка и её разрешение**: если уникальное значение занято
  удалённой записью, безопасное действие в мире soft delete —
  восстановить старую запись (restore), а не создавать дубль.

## Что в теме

1. Soft delete пользователя: строка остаётся в БД с `deleted = true`,
   физического DELETE нет.
2. Новый User с тем же email после soft delete — UNIQUE блокирует
   создание (отчёт: нарушение, активных 0, удалённых 1).
3. Обычный UNIQUE-констрейнт и soft-deleted запись: дубль блокируется
   и среди активных, и против удалённой строки.
4. Поиск только активного User по email (finder без `@Where` видит
   удалённые — фильтр делает сервис).
5. Restore удалённого User: та же строка, тот же id, `deleted = false`.
6. Restore при существующем АКТИВНОМ User с тем же email: конфликт,
   email не возвращается, активный пользователь не затрагивается.
7. Альтернативная стратегия: soft delete с обнулением email (NULL) —
   значение освобождается, новый пользователь его занимает.
8. Soft delete и уникальный username (NOT NULL): tombstone-замена
   значения, оригинальный username освобождается.
9. Soft delete и уникальный внешний ключ: подписка переживает
   удаление родителя, FK валиден, новый пользователь — своя запись.
10. Ловушка: email занят удалённой записью — диагностика +
    разрешение через restore (дубль не создаётся).

## Артефакт студента

Один накопительный сервис в `src/main/java`:

- пакет `com.example.jpalab.service`, класс `SoftDeleteUniqueService`,
  `@Service("softDeleteUniqueService")`;
- `@PersistenceContext EntityManager` (или репозитории) +
  `TransactionTemplate` (каждое сценарное изменение — в своей
  транзакции);
- 10 методов, каждый добавляется своим заданием (стартовый код
  класса — в TASK-01):

| Задание | Метод | Что делает |
|---------|-------|------------|
| 01 | `int softDeleteByEmail(String email)` | soft delete активного пользователя по email (UPDATE флага), возвращает число помеченных |
| 02 | `Map<String,Object> createAfterSoftDeleteReport(String email, String username)` | попытка создать User с email, занятым удалённой строкой; отчёт: violation / созданный ли / счётчики |
| 03 | `Map<String,Object> uniquenessScopeReport(String email, String secondUsername)` | дубль email блокируется и среди активных, и после soft delete; отчёт по обоим этапам |
| 04 | `Map<String,Object> findActiveByEmailReport(String email)` | поиск только активных: activeId / activeCount / totalRowsByEmail |
| 05 | `Map<String,Object> restoreByEmailReport(String email)` | restore удалённого по email: restored / id / deleted / email / activeByEmail |
| 06 | `Map<String,Object> restoreReport(long id, String originalEmail)` | restore по id; возвращает originalEmail только если он свободен, иначе конфликт; отчёт |
| 07 | `Map<String,Object> softDeleteReleasingEmailReport(String email, String newUsername)` | soft delete с обнулением email + создание нового User с этим email |
| 08 | `Map<String,Object> softDeleteReleasingUsernameReport(String username, String newEmail)` | soft delete с tombstone-заменой username + новый User с оригинальным username (новый email) |
| 09 | `Map<String,Object> uniqueFkReport(String email, String newUsername, String newPlan)` | soft delete (email освобождён) + новый User + его подписка; отчёт по выживанию старой подписки |
| 10 | `Map<String,Object> emailTrapReport(String email, String newUsername)` | ловушка: диагностика занятости email удалённой строкой + разрешение через restore |

Все отчёты — `Map<String,Object>`: ключи и типы значений
фиксированы в каждом `TASK-XX.md` (счётчики — `Long`, id — `Long`,
флаги — `Boolean`, строки — `String` или `null`).

Методы накапливаются: каждое следующее задание добавляет свой метод,
не меняя прежние.

## Конвенции

- Тесты: `src/test/java/com/example/jpalab/tasks/38-soft-delete-unique/TASK01Test.java` …
  `TASK10Test.java`, пакет `com.example.jpalab.tasks.t38`,
  `@SpringBootTest`, не-транзакционные.
- Проверка:
  `mvn -Dtest=com.example.jpalab.tasks.t38.TASK01Test#softDeleteKeepsRowInDatabase`
  (полные команды — в каждом `TASK-XX.md`).
- Инфраструктура: сущности `User` / `UserSubscription` и
  `UserRepository` / `UserSubscriptionRepository` уже созданы в
  `src/main` — без soft-delete-поведения; soft delete здесь — явный
  UPDATE флага сервисом студента (не аннотации темы 27).
- Тесты: сценарные транзакции — `TransactionTemplate` (создание
  фикстур) и внутри методов студента; состояние БД — native-SELECT
  (`JdbcTemplate`, мимо L1-кэша); форма SQL (задание 01) —
  `SqlCapture`. Фикстуры изолированы именами `T38-<NN>-…`; очистка —
  полная (`user_subscriptions`, `users`) в `@AfterEach`.
- Тесты зелёные только после правильной реализации; решения в
  `src/main` не кладутся, каталога `answers/` нет.

## Границы (антидубли)

- НЕ дублирует тему 27 (soft delete): механика аннотаций
  `@SQLDelete`/`@Where` не повторяется — на `User` их нет, soft delete
  здесь явный UPDATE; `Memo` не используется. Здесь — следствия
  soft delete для уникальных ограничений и стратегии их обхода.
- НЕ дублирует тему 12 (Auditing/`@Version`): у `User` ни того ни
  другого.
- НЕ дублирует тему 39 (optimistic retry): конфликты UNIQUE здесь не
  «гонки», а детерминированное ограничение на физические строки;
  retry-паттерн не используется.
- Уникальный FK (задание 09) — только на связке `User`/`UserSubscription`;
  общие каскады/связи — темы 05/06.
