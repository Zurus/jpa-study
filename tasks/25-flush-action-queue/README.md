# Тема 25. Flush и ActionQueue

Тема про то, КАК и В КАКОМ ПОРЯДКЕ JPA/Hibernate превращает изменения
persistence context в SQL. Ключевая идея: `persist`, dirty-изменение
managed-сущности, `remove` и правки коллекций НЕ пишут SQL сразу — они
ставят отложенные действия в очередь ActionQueue, а выполняется всё
при `flush` (явном `em.flush()` или авто-flush перед запросом/commit),
причём в ФИКСИРОВАННОМ относительном порядке групп действий. Все
сценарии строятся на связке `Category 1—N Product`
(`products` — `@OneToMany(mappedBy, LAZY, cascade = ALL,
orphanRemoval = true)`, контейнер — `List`, т.е. bag) внутри честных
транзакций (`TransactionTemplate`), а не в транзакционном тесте:
границы сессий — реальные.

## Теория в одном абзаце

До flush изменение — это только память. `em.persist(new)` ставит
`EntityInsertAction`, dirty-изменение managed-сущности —
`EntityUpdateAction`, `em.remove(managed)` — `EntityDeleteAction`,
вынимание «взрослого» элемента из коллекции при `orphanRemoval` —
`OrphanRemovalAction`, правки коллекций — `CollectionRemoveAction` /
`CollectionUpdateAction` / `CollectionRecreateAction`. При flush
`ActionQueue` выполняет группы в порядке: orphan-removal → INSERT
новых сущностей (родители раньше детей — иначе FK в INSERT ребёнка
окажется висящей) → UPDATE dirty → CollectionRemove → CollectionUpdate
→ CollectionRecreate → DELETE сущностей (дети раньше родителей —
иначе FK осталась бы висящей). Порядок групп гарантирован; внутри
группы — порядок добавления в очередь.

## Что в теме

- создание пары «родитель + ребёнок» двумя явными persist: INSERT
  категории раньше INSERT товара;
- dirty-изменение managed товара без `save()`: при flush ровно один
  UPDATE строки;
- persist + явный `em.flush()` + запрос в той же транзакции: INSERT
  виден запросу — в SQL-логе INSERT раньше COUNT;
- `em.remove` + flush: ровно один DELETE строки, auxiliary-DELETE по
  элементным коллекциям товара — ПЕРЕД DELETE самой строки;
- смешанная транзакция (persist новой категории + dirty-цена +
  удаление другого товара): порядок действий — INSERT → UPDATE →
  DELETE;
- добавление нового товара в существующую категорию: один INSERT с
  FK сразу, UPDATE не нужен;
- перенос товара между категориями: ровно один UPDATE (смена FK),
  не delete+insert; при orphanRemoval вынимать из старой коллекции
  нельзя;
- orphanRemoval: вынимание «взрослого» товара из инициализированной
  коллекции — физическое удаление строки (auxiliary-DELETE сначала);
- cascade persist: один persist категории тащит товар — порядок
  «родитель раньше ребёнка» сохраняется;
- удаление категории с товарами: все DELETE товаров — РАНЬШЕ DELETE
  категории (иначе FK висящая).

## Важные факты стека (проверены экспериментально)

- Среда: Hibernate 6.4.4, Java 17, Spring Boot 3, H2, JPA 3.1.
  Тесты темы — `@SpringBootTest` БЕЗ транзакции: сценарий выполняется
  в собственной транзакции (`TransactionTemplate` внутри метода
  студента), поэтому flush/commit — реальные.
- Перехват SQL — тестовая инфраструктура темы:
  `com.example.jpalab.sql.SqlCapture` (реализация
  `StatementInspector`), зарегистрирована в `application.properties`
  строкой `spring.jpa.properties.hibernate.session_factory.statement_inspector=...`.
  Вокруг вызова студента делается `SqlCapture.start()` … `stop()`,
  затем `SqlCapture.statements()` — список SQL-выражений в порядке
  выполнения. Перехват работает ПО ВЫПОЛНЕНИЮ (prepared statement
  создаётся при каждом вызове — JBC-кэш в этом стеке не скрывает
  повторы), поэтому список совпадает с числом реально выполненных
  выражений.
- Тесты проверяют ОТНОСИТЕЛЬНЫЙ ПОРЯДОК и ЧИСЛО операций, а не
  точный текст SQL: типы `insert into ...` / `update ...` /
  `delete from ...` и таблица. Точный текст генерируемого Hibernate
  SQL менять не нужно и на него опираться не стоит.
- Удаление Product всегда тянет за собой auxiliary-DELETE по трём
  вспомогательным таблицам (`product_attributes` и `product_tags` —
  @ElementCollection, `product_tag_link` — M2M-связка); они выполняются
  РАНЬШЕ DELETE самой строки товара.
- IDENTITY-ключи: INSERT сущности с IDENTITY выполняется сразу при
  `persist` (нужен id для FK детей), но ORDER действий всё равно
  задаёт «родитель раньше ребёнка».
- Однакостороннее добавление в inverse-коллекцию
  (`c.getProducts().add(p)` без `p.setCategory(c)`) НЕ создаёт
  связь: FK остаётся null. Связь создаёт OWNING-сторона
  (`products.category_id`).

## 10 заданий в порядке роста сложности

| № | Сложность | Тема |
|---|-----------|------|
| 01 | 1/10 | Создание категории + товара: INSERT родителя раньше INSERT ребёнка |
| 02 | 2/10 | Dirty-изменение managed-товара: при flush ровно один UPDATE |
| 03 | 3/10 | persist + flush + запрос: INSERT виден COUNT-запросу той же транзакции |
| 04 | 4/10 | em.remove + flush: один DELETE строки, auxiliary-DELETE раньше |
| 05 | 5/10 | Смешанная транзакция: порядок INSERT → UPDATE → DELETE |
| 06 | 6/10 | Новый товар в существующей категории: INSERT с FK, без UPDATE |
| 07 | 7/10 | Перенос товара: ровно один UPDATE FK, без delete/insert |
| 08 | 8/10 | orphanRemoval: «взрослый» orphan физически удаляется |
| 09 | 9/10 | Cascade persist: один persist родителя, порядок сохранён |
| 10 | 10/10 | Удаление категории с товарами: все дети удалены раньше родителя |

## Артефакт темы

Сервис `com.example.jpalab.service.ActionQueueService` (имя бина —
`actionQueueService`) с 10 методами (сигнатуры — в «Стартовом коде»
каждого задания). Задания накопительные: сервис создаётся в задании
01 и пополняется методами по мере выполнения. Каждый метод
выполняет сценарий в ОДНОЙ транзакции (`TransactionTemplate`), чтобы
flush/commit были реальными.

## Правила проекта

- Решения писать только в `src/main/java`; каталога `answers/` нет.
- `mvn test-compile` — сборка; `bash verify-links.sh` — проверка
  команд в TASK-файлах; точные команды запуска — в каждом TASK-XX.md.
- Тесты темы — `@SpringBootTest` не-транзакционные; сценарные
  транзакции — `TransactionTemplate`; порядок и число SQL —
  `SqlCapture` (StatementInspector) + `SqlOrderSupport` (помощник
  для относительного порядка, уже в `src/test`).
- Перед каждым вызовом студента тест делает `SqlCapture.start()`,
  после — `stop()`, затем читает `statements()`.

## Разграничение с другими темами

- Жизненный цикл (тема 11): там persist/merge/remove как переходы
  состояний; здесь — что эти операции делают с ОЧЕРЕДЬЮ действий
  и порядком SQL при flush.
- @Modifying (тема 09): bulk-обновления мимо persistence context;
  здесь — только «обычные» операции через сессию и их отложенное
  выполнение.
- Collections (тема 24): там — когда коллекция грузится и что делает
  обращение к ней; здесь коллекции — источник действий ActionQueue
  (OrphanRemoval/CollectionRemove/CollectionRecreate) и их места
  в общем порядке flush.
- Транзакции (тема 19): там — границы и атомарность; здесь flush
  как этап ВНУТРИ транзакции.
- N+1 и кэши (темы 21–23): не пересекаются; здесь счётчик — не
  «сколько запросов», а «в каком порядке выполнились DML».
