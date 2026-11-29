# Тема 22. Second-level cache

Второй уровень кэша JPA/Hibernate живёт ВНЕ транзакции: это общее
хранилище (region) на весь `SessionFactory`, куда кэшируются сущности
и коллекции между транзакциями. В Hibernate 6.4 включение кэша —
аннотация `@org.hibernate.annotations.Cache(usage = CacheConcurrencyStrategy.X)`
(в Hibernate 5 она называлась `@Cacheable`; отдельной аннотации для
коллекций нет — тот же `@Cache` ставится и на поле коллекции).
Провайдер хранения — JCache, в проекте используется in-memory
реализация Caffeine. Тема: включить кэширование сущности и коллекции,
понять невалидацию (UPDATE/DELETE/изменение коллекции), устаревание
при внешних изменениях, явную выгрузку (evict), стратегии
конкурентности и статистику регионов. First-level cache (тема 21) в
этих сценариях присутствует всегда, но измеряем мы именно второй
уровень: повторные чтения в ДРУГИХ транзакциях.

## Что в теме

- включение SLC для сущности: `@Cache(usage = ...)` на Book, второй
  `find` в другой транзакции — 0 SQL, регион показывает miss/hit/put;
- UPDATE внутри транзакции перезаписывает запись SLC «на месте»:
  следующий find без SQL и с новым значением;
- DELETE удаляет запись из региона: следующий find идёт в БД
  (1 SELECT, результат null);
- внешнее изменение через JDBC SLC не видно: find отдаёт устаревшее
  значение без SQL, запись остаётся в регионе (containsEntity=true);
- кэширование коллекции: `@Cache` на поле `genres`, первый доступ —
  2 SQL (сущность + коллекция), повторный в новой транзакции — 0 SQL;
- изменение коллекции инвалидирует её запись: перечитывание — 1 SQL
  (коллекция из БД, сущность из кэша) с новым содержимым;
- явная выгрузка одной записи `evictEntityData(Book.class, id)`:
  следующий find — 1 SQL, ещё следующий — 0 SQL;
- смена стратегии конкурентности на TRANSACTIONAL и проверка её
  через мета-модель (`EntityPersister` → `AccessType`);
- выгрузка всего региона сущности `evictEntityData(Book.class)`:
  `containsEntity` ложь для всех, перечитывание — промахи в регионе;
- финальный сценарий: устаревшее значение после внешнего
  JDBC-UPDATE, целенаправленный evict, перечитание актуального
  значения и повторный hit.

## Важные факты стека (проверены экспериментально)

- Hibernate 6.4: аннотаций `@Cacheable` / `@CollectionCache` НЕТ —
  есть `@org.hibernate.annotations.Cache(usage = ...)`,
  `usage` по умолчанию `NONE` (то есть голый `@Cache` кэш НЕ
  включает), стратегии: `NONE`, `READ_ONLY`, `NONSTRICT_READ_WRITE`,
  `READ_WRITE`, `TRANSACTIONAL`. Для коллекции — тот же `@Cache`
  на поле.
- Провайдер: `hibernate-jcache` + Caffeine (автоопределение JCache
  провайдера). Свойства уже в `application.properties`:
  `hibernate.cache.use_second_level_cache=true` и
  `..._statistics=true`.
- Подсчёт SQL — `getPrepareStatementCount()` (считает выполненные
  prepared-выборы), `Statistics.clear()` перед окном замера; JDBC
  (JdbcTemplate) не проходит через Hibernate и не попадает в счётчик.
- Регионы: имена — `getSecondLevelCacheRegionNames()` →
  `com.example.jpalab.entity.Book` и
  `com.example.jpalab.entity.Book.genres`; статистика региона —
  `getCacheRegionStatistics(name)` → put/hit/miss. `clear()`
  сбрасывает и эти счётчики — измерения делайте в одном окне.
- Запись СУЩНОСТИ: при INSERT не кладётся (первый find после
  создания — 1 SQL), кладётся при LOAD; при UPDATE (READ_WRITE /
  TRANSACTIONAL) перезаписывается «на месте» (следующий find —
  0 SQL с новым значением); при DELETE удаляется (следующий find —
  1 SQL, null).
- Запись КОЛЛЕКЦИИ: первый доступ — +1 SQL, запись кладётся;
  изменение коллекции инвалидирует запись — следующее перечитывание
  1 SQL с новым содержимым (сущность при этом из кэша).
- Внешнее изменение (JDBC, autocommit) SLC не инвалидирует: кэш
  отдаёт устаревшее значение, пока запись не будет удалена/обновлена
  через Hibernate или явно выгружена.
- API выгрузки: `sessionFactory.getCache()` (`org.hibernate.Cache`):
  `evictEntityData(Class, id)`, `evictEntityData(Class)`,
  `containsEntity(Class, id)`, `evictAll()`.
- Мета-модель:
  `(SessionFactoryImplementor) sessionFactory` →
  `getRuntimeMetamodels().getMappingMetamodel().getEntityDescriptor(имя)`
  → `hasCache()`, `getCacheAccessStrategy().getAccessType()`.
- `jakarta.persistence.Cache` (JPA 3.1) минимален (contains/evict/
  unwrap) — getCacheNames/getStatistics там НЕТ; используйте
  `org.hibernate.Cache` и `org.hibernate.stat.Statistics`.

## 10 заданий в порядке роста сложности

| № | Сложность | Тема |
|---|-----------|------|
| 01 | 1/10 | Сущность в SLC: второй find в другой транзакции без SQL (регион: miss=1, hit=1) |
| 02 | 2/10 | UPDATE перезаписывает запись SLC: следующий find без SQL с новым значением |
| 03 | 3/10 | DELETE удаляет запись: следующий find — 1 SELECT и null |
| 04 | 4/10 | Внешний JDBC-UPDATE не виден: find без SQL со старым значением, запись в регионе |
| 05 | 5/10 | Коллекция в SLC: первый доступ 2 SQL, повторный в новой транзакции 0 SQL |
| 06 | 6/10 | Изменение коллекции инвалидирует запись: перечитывание 1 SQL с новым содержимым |
| 07 | 7/10 | Явный evict одной записи: следующий find 1 SQL, ещё следующий 0 SQL |
| 08 | 8/10 | Стратегия TRANSACTIONAL: проверка через EntityPersister → AccessType |
| 09 | 9/10 | Evict всего региона: containsEntity=false, перечитывание — 2 промаха региона |
| 10 | 10/10 | Старое значение после внешнего коммита: evict + перечитание актуального, повторный hit |

## Правила проекта

- Решения писать только в `src/main/java`: артефакты темы —
  аннотации `@Cache(usage = ...)` на `Book` (сущность и/или поле
  `genres`) и сервис `com.example.jpalab.service.BookCacheService`
  (`@Service`, `@PersistenceContext EntityManager`, методы
  `@Transactional`); сигнатуры — в «Стартовом коде» заданий;
  каталога `answers/` нет.
- `mvn test-compile` — сборка; `bash verify-links.sh` — проверка
  команд в TASK-файлах; точные команды запуска — в каждом TASK-XX.md.
- Тесты темы не транзакционные: реальная транзакция — через
  `TransactionTemplate`, количество SQL — Hibernate Statistics.
- Задания накопительные: каждое следующее предполагает выполненными
  предыдущие (в том числе аннотации на `Book`).

## Разграничение с другими темами

- First-level cache (тема 21): про persistence context ВНУТРИ одной
  транзакции — здесь кэш между транзакциями (второй и третий find
  в разных транзакциях), L1 в каждом тесте присутствует, но
  измеряем hit/miss именно второго уровня.
- N+1 (тема 07): про стратегии загрузки коллекций (fetch join,
  batch) — здесь `genres` только как объект кэширования SLC
  (каждый тест — одна сущность, одна коллекция).
- `@Version` (тема 12): у `Book` нет версии; то, что READ_WRITE
  перезаписывает запись «на месте», используем как факт, а не
  изучаем versioning.
- ActionQueue/flush (тема 25): flush/commit здесь только как момент
  фиксации изменения (и невалидации кэша), очередь операций не
  изучаем.
