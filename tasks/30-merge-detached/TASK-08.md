# Задание 08. persist vs merge: строгий и универсальный

- Тема: merge() и detached entity
- Difficulty: 8/10
- Что нужно сделать:
  1. Добавьте в `MergeService` метод
     `persistVsMergeContrast(Long existingProductId)`.
  2. Реализуйте (все шаги — отдельные транзакции; число INSERT/SELECT
     каждого шага посчитайте по дельте `SqlCapture.statements().size()`
     до/после шага — тест уже вооружил перехват вокруг всего вызова,
     `SqlCapture.start()/stop()` внутри метода НЕ вызывать):
     - tx1: `Product p = em.find(Product.class, existingProductId)` —
       detached, состояние не менять;
     - (a) tx: создайте НОВЫЙ Product (id = null, имя
       "T30-08-PERSISTED"), `em.persist(it)`; зафиксируйте:
       `em.contains(it)` (до commit) и число INSERT/SELECT в шаге;
     - (b) tx: создайте ещё один НОВЫЙ Product ("T30-08-MERGED"),
       `m = em.merge(it)`; зафиксируйте: `m != it`,
       `it.getId() == null` (id переданного инстанса) и число
       INSERT/SELECT в шаге;
     - (c) tx: попробуйте `em.persist(p)` — у p уже есть id.
       Исключение выйдет из транзакции; поймайте его в методе и
       зафиксируйте simple name исключения;
     - (d) tx: `m2 = em.merge(p)` — та же сущность с id, теперь через
       merge; зафиксируйте: что он выполнился без исключений
       (true/false) и число SELECT/UPDATE в шаге.
  3. Верните `Map<String, Object>` с ключами:
     `"persistNewInputManaged"` (Boolean), `"persistNewInserts"`
     (Long), `"persistNewSelects"` (Long),
     `"mergeNewReturnedNotSame"` (Boolean), `"mergeNewInputIdNull"`
     (Boolean), `"persistExistingException"` (String),
     `"mergeExistingWorks"` (Boolean), `"mergeExistingSelects"` (Long),
     `"mergeExistingUpdates"` (Long).
  Тест сеет один товар, вызывает метод (SQL вокруг вызова
  перехватывается тестом целиком) и проверяет:
  [true, 1, 0, true, true, "EntityExistsException", true, 1, 0] —
  persist оживляет переданный инстанс (1 INSERT, 0 SELECT), merge
  нового возвращает копию и id исходного остаётся null (1 INSERT,
  0 SELECT), persist с существующим id падает
  `EntityExistsException`, merge той же сущности работает (1 SELECT,
  0 UPDATE — состояние не менялось); в таблице `products` стало 3
  строки.
- Стартовый код (добавить в `MergeService`):

```java
    /**
     * Тема 30, задание 08: контраст persist и merge — см.
     * tasks/30-merge-detached/TASK-08.md, пункты 2-3.
     */
    public Map<String, Object> persistVsMergeContrast(Long existingProductId) {
        // TODO: тема 30, задание 08
        throw new UnsupportedOperationException("TASK-08");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t30.TASK08Test#persistStrictVsMergeUniversal
```

- Критерий приёмки:
  - тест зелёный;
  - persist(new): переданный инстанс в контексте, 1 INSERT, 0 SELECT;
  - merge(new): возвращён другой инстанс, id переданного — null,
    1 INSERT, 0 SELECT;
  - persist(existing) — `EntityExistsException`;
  - merge(existing) — работает, 1 SELECT, 0 UPDATE;
  - число строк в `products` выросло на 2.
- Подсказка (не решение):
  persist принимает только transient-сущности (id = null), у
  «старых» он бросает `EntityExistsException`; merge универсален —
  по id решает: INSERT или копия состояния. Инстансы: persist — тот
  самый, merge — всегда копия.
