# Задание 10. Ловушка: merge, изменения оригинала и спасение изменения

- Тема: merge() и detached entity
- Difficulty: 10/10
- Что нужно сделать:
  1. Добавьте в `MergeService` метод
     `mergeThenChangeOriginalTrap(Long productId, String firstChange,
     String secondChange)`.
  2. Реализуйте сценарий «пользователь правит и «сохраняет»»:
     - tx1: `Product p = em.find(Product.class, productId)`; commit;
     - `p.setName(firstChange)` — правка «пользователем»;
     - tx2: `Product m = em.merge(p)`; commit — «сохранение»;
     - `p.setName(secondChange)` — «пользователь» продолжает править
       тот же объект, считая его «уже подключённым к БД» — ЛОВУШКА:
       после merge оригинал detached, и это изменение ничего не
       сохранит;
     - в отдельной короткой транзакции прочитайте текущее имя из БД
       (`em.find`) и зафиксируйте его;
     - tx3: предпримите «очевидное» спасение — `em.merge(p)`.
       Попавшееся исключение вылетит из транзакции; поймайте его в
       методе и зафиксируйте simple name;
     - tx4: правильное спасение: `Product p2 = em.find(Product.class,
       productId)`; `p2.setName(secondChange)`; commit.
  3. Верните `Map<String, Object>` с ключами:
     `"dbAfterFirstMerge"` (String — имя в БД после первого merge),
     `"originalInMemory"` (String), `"copyName"` (String — имя в
       копии `m`), `"secondMergeException"` (String — simple name
       исключения из tx3, либо null), `"rescueSucceeded"` (Boolean).
  Тест сеет один товар, перехватывает SQL вокруг всего вызова и
  проверяет: dbAfterFirstMerge == firstChange (secondChange молча
  потеряна — в БД её нет), originalInMemory == secondChange,
  copyName == firstChange (объекты разошлись: в оригинале новое
  значение, в копии — старое); «очевидное» повторное merge оригинала
  бросает `OptimisticLockException` — после первого merge `@Version` у
  оригинала устарел (он «помнит» версию на момент загрузки, а строка
  в БД уже сменилась), и merge при загрузке строки отказывается
  сливать устаревшее состояние; rescueSucceeded == true — изменение
  спасено перезагрузкой сущности и повторным применением. В SQL
  ровно 5 SELECT по таблице `products` (find в tx1, merge в tx2,
  чтение в отдельной tx, SELECT провалившегося merge в tx3, find в
  tx4) и ровно 2 UPDATE (merge в tx2 и спасение в tx4); после вызова
  имя в БД == secondChange.
- Стартовый код (добавить в `MergeService`):

```java
    /**
     * Тема 30, задание 10: ловушка — см.
     * tasks/30-merge-detached/TASK-10.md, пункты 2-3.
     */
    public Map<String, Object> mergeThenChangeOriginalTrap(Long productId,
                                                           String firstChange,
                                                           String secondChange) {
        // TODO: тема 30, задание 10
        throw new UnsupportedOperationException("TASK-10");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t30.TASK10Test#mergeThenChangeOriginalLosesUpdateUntilReload
```

- Критерий приёмки:
  - тест зелёный;
  - после первого merge в БД firstChange, secondChange в БД нет;
  - в памяти: оригинал — secondChange, копия — firstChange;
  - повторный merge оригинала — `OptimisticLockException`;
  - спасение через `em.find` + повторное применение — успешно;
  - в SQL ровно 5 SELECT и ровно 2 UPDATE по таблице `products`;
  - после вызова имя в БД — secondChange.
- Подсказка (не решение):
  merge проверяет `@Version` сливаемого объекта при загрузке строки:
  устаревшая версия — `StaleObjectStateException` (обёрнутая в
  `OptimisticLockException`). Правка после merge не редактирует и не
  «подключает» объект — она создаёт новую «редакцию», и сохранить её
  можно только на свежем управляемом инстансе.
