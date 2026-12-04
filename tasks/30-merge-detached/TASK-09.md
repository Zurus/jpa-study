# Задание 09. save(detached): маршрутизация Spring Data в merge

- Тема: merge() и detached entity
- Difficulty: 9/10
- Что нужно сделать:
  1. Добавьте в `MergeService` метод
     `saveDetachedRoutesToMerge(Long productId, String newName)`.
  2. Реализуйте:
     - tx1: `Product p = em.find(Product.class, productId)`; commit —
       инстанс detached; `p.setName(newName)`;
     - (a) напрямую (без собственной транзакции —
       `SimpleJpaRepository.save` сам транзакционный) вызовите
       `Product saved = productRepository.save(p)`; зафиксируйте:
       `saved != p` и число SELECT/UPDATE в этом вызове — по дельте
       `SqlCapture.statements().size()` до/после вызова (тест уже
       вооружил перехват вокруг всего вызова; `SqlCapture.start()/stop()`
       внутри метода НЕ вызывать);
     - (b) создайте НОВЫЙ Product (id = null),
       `Product saved2 = productRepository.save(np)`; зафиксируйте:
       `saved2 == np` и число INSERT/SELECT в этом вызове (тем же
       способом — дельта до/после).
  3. Верните `Map<String, Object>` с ключами:
     `"detachedReturnedNotSame"` (Boolean), `"detachedSelects"`
     (Long), `"detachedUpdates"` (Long), `"newReturnedSame"`
     (Boolean), `"newInserts"` (Long), `"newSelects"` (Long).
  Тест сеет один товар, перехватывает SQL вокруг вызова и проверяет:
  [true, 1, 1, true, 1, 0] — save для сущности с id маршрутизирует в
  merge (возвращена КОПИЯ, 1 SELECT + 1 UPDATE), для новой — в
  persist (тот же инстанс, 1 INSERT, 0 SELECT); в БД имя товара
  обновилось, число строк стало 2.
- Стартовый код (добавить в `MergeService`):

```java
    /**
     * Тема 30, задание 09: save для detached (с id) и для new —
     * см. tasks/30-merge-detached/TASK-09.md, пункты 2-3.
     */
    public Map<String, Object> saveDetachedRoutesToMerge(Long productId,
                                                         String newName) {
        // TODO: тема 30, задание 09
        throw new UnsupportedOperationException("TASK-09");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t30.TASK09Test#saveRoutesDetachedToMergeAndNewToPersist
```

- Критерий приёмки:
  - тест зелёный;
  - save(detached): возвращён другой инстанс, 1 SELECT, 1 UPDATE;
  - save(new): возвращён тот же инстанс, 1 INSERT, 0 SELECT;
  - имя товара в БД обновлено, в таблице 2 строки.
- Подсказка (не решение):
  `SimpleJpaRepository.save` решает «persist или merge» по
  `isNew(entity)` — для `Product` это «id == null»: с id идёт путь
  merge (копия + SELECT), без id — persist (тот же инстанс).
