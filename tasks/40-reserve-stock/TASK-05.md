# Задание 05. PESSIMISTIC_READ в момент пред-резервной проверки

- Тема: Пессимистичная блокировка: reserve stock
- Difficulty: 5/10
- Что нужно сделать:
  1. Добавьте в `ProductRepository` метод блокирующего чтения —
     стартовая сигнатура:

     ```java
     // TODO: задание 40/05 — блокирующее чтение товара по id для
     // пред-резервной проверки (PESSIMISTIC_READ).
     Optional<Product> findReserveRead(Long id);
     ```

     Запрос (JPQL) и режим блокировки дописываете вы.
  2. В сервисе добавьте метод
     `Map<String, Object> readLockDecisionReport(Long id, int requested)`
     — пред-резервная проверка «хватит ли остатка на requested единиц»,
     где решение должно строиться только на закоммиченном значении:
     - метод запускает поток-писатель W: в СВОЕЙ транзакции W уменьшает
       остаток на 4 (с 5 до 1), делает `flush` (UPDATE записан — W
       держит строковую блокировку и ЕЩЁ НЕ коммитил), отсчитывает
       лоч `wAtUpdate`, затем держит не-закоммиченное обновление
       1500 мс и только потом коммитит (лоч `wDone`);
     - главный поток дожидается `wAtUpdate` (обновление W в этот момент
       точно ещё не закоммичено), затем в СВОЕЙ транзакции делает
       блокирующее чтение `findReserveRead(id)` (PESSIMISTIC_READ) и
       замеряет длительность этого чтения (`readElapsedMillis`);
     - решение: `sufficient = stockAtLockedRead >= requested`;
     - после коммита W (`wDone`) метод делает простое чтение остатка
       (без блокировки) и сравнивает с `stockAtLockedRead`:
       `decisionOnCommittedValue` (Boolean) — true, если решение
       построено на закоммиченном значении;
     - отчёт:
       - `stockAtLockedRead` (Long) — остаток, прочитанный блокирующим
         чтением (ожидается 1 — значение, закоммиченное W);
       - `sufficient` (Boolean) — «хватает ли на requested» (1 >= 3 —
         false);
       - `readElapsedMillis` (Long) — длительность блокирующего чтения
         (оно ждало коммита W, ~1500 мс);
       - `decisionOnCommittedValue` (Boolean).
- Стартовый код (добавить в `StockReserveService`):

```java
    /**
     * Задание 05: пред-резервная проверка под PESSIMISTIC_READ.
     * Писатель держит не-закоммиченный UPDATE (остаток 5 -> 1)
     * 1500 мс; блокирующее чтение начинается после его сигнала
     * wAtUpdate и должно дождаться коммита.
     * Отчёт: stockAtLockedRead (Long) / sufficient (Boolean) /
     * readElapsedMillis (Long) / decisionOnCommittedValue (Boolean).
     */
    public Map<String, Object> readLockDecisionReport(Long id, int requested) {
        // TODO: поток-писатель (flush -> wAtUpdate -> держит 1500 мс ->
        //       commit -> wDone); главный поток: wAtUpdate ->
        //       findReserveRead (PESSIMISTIC_READ, с замером) -> решение;
        //       после wDone — сравнение с простым чтением; отчёт.
        throw new UnsupportedOperationException("TASK-05");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t40.TASK05Test#lockedReadDecidesOnCommittedValue
```

- Критерий приёмки:
  - тест зелёный;
  - товар с остатком 5, `requested = 3`:
    `stockAtLockedRead = 1` (закоммиченное W значение, а не 5 —
    пред-коммитный снапшот), `sufficient = false`,
    `readElapsedMillis` в пределах 800–5000 мс (чтение ждало коммита W),
    `decisionOnCommittedValue = true`; в БД (native-SELECT) остаток 1.
- Почему это детерминировано:
  - момент начала блокирующего чтения фиксирован лочом: UPDATE W ещё
    не закоммичен и держит строку; PESSIMISTIC_READ в H2 — тот же
    `for update` (тема 20/08), поэтому чтение блокируется, дожидается
    коммита W и видит 1. Обычное (неблокирующее) чтение READ COMMITTED
    мгновенно прочитало бы пред-коммитный снапшот 5 и приняло решение
    «хватает» — на неактуальном значении.
- Границы темы:
  - механика «блокирующее чтение ждёт коммита писателя и видит новое
    значение» введена в теме 20/02 (там — голый факт); здесь —
    прикладной сценарий: пред-резервная проверка (PESSIMISTIC_READ) не
    должна строить решение «хватает / не хватает» на не-закоммиченном
    снапшоте.
- Подсказка (не решение):
  - замер `readElapsedMillis` — вокруг самого вызова `findReserveRead`
    (без ожидания лочей);
  - писатель держит строку между `flush` и commit — sleep внутри
    транзакции, как в теме 20/06.
