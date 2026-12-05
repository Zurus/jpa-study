# Задание 10. Ловушка: матрица путаницы orphanRemoval vs cascade = REMOVE

- Тема: orphanRemoval vs cascade = REMOVE
- Difficulty: 10/10
- Что нужно сделать:
  1. Добавьте в `OrphanCascadeService` метод `confusionReport()`.
  2. Реализуйте сценарий-матрицу (все имена родителей — с префиксом
     «T31-10 »; имена детей — по вашему усмотрению, но различимые
     внутри теста):
     - S1: сид — `OrphanParent` **«T31-10 ORPHAN-1»** с 1 ребёнком и
       `CascadeParent` **«T31-10 CASCADE-1»** с 1 ребёнком (persist
       детей у CASCADE — явный);
     - S2: у ORPHAN-1 выньте ребёнка из коллекции (без em.remove);
     - S3: у CASCADE-1 выньте ребёнка из коллекции (без em.remove);
     - S4: создайте **«T31-10 ORPHAN-2»** с 2 детьми и `em.remove`
       его;
     - S5: создайте **«T31-10 CASCADE-2»** с 2 детьми и `em.remove`
       его;
     - S6: создайте **«T31-10 ORPHAN-3»**, добавьте в коллекцию
       transient-ребёнка и `em.persist` **только родителя**;
     - S7: создайте **«T31-10 CASCADE-3»**, добавьте в коллекцию
       transient-ребёнка и `em.persist` **только родителя**.
  3. Верните матрицу `Object[]{f1, f2, f3, f4, f5a, f5b}`
     (Boolean × 6):
     - f1 — у CASCADE-1 ребёнок, вынутый из коллекции, **жив** в БД
       (FK цела);
     - f2 — у ORPHAN-1 тот же приём **удалил** ребёнка (DELETE);
     - f3 — у ORPHAN-2 (маппинг БЕЗ cascade = REMOVE) `em.remove`
       родителя удалил и детей, и родителя;
     - f4 — у CASCADE-2 `em.remove` родителя удалил и детей, и
       родителя;
     - f5a — transient-ребёнок ORPHAN-3 **сохранён** вместе с
       родителем (PERSIST в маппинге OrphanParent);
     - f5b — transient-ребёнок CASCADE-3 **сохранён** вместе с
       родителем (ожидаемо: НЕТ — cascade = REMOVE не включает
       PERSIST).
     Ожидаемая матрица: **[true, true, true, true, true, false]**.
  Тест перехватывает SQL вокруг всего вызова и проверяет матрицу и
  полный учёт SQL: `insert into orphan_parents` = 3 (S1+S4+S6),
  `insert into orphan_children` = 4 (S1:1 + S4:2 + S6:1 через PERSIST),
  `insert into cascade_parents` = 3, `insert into cascade_children` =
  3 (S1:1 + S5:2 + S7:0 — без PERSIST transient не вставится),
  `delete from orphan_children` = 3 (S2:1 + S4:2),
  `delete from orphan_parents` = 1 (S4),
  `delete from cascade_children` = 2 (S3:0 + S5:2),
  `delete from cascade_parents` = 1 (S5). Итоговое состояние БД:
  живы ORPHAN-1 (без детей) и ORPHAN-3 (с единственным
  PERSIST-ребёнком); CASCADE-1 (ребёнок ЦЕЛ со своим parent_id) и
  CASCADE-3 (без строк детей).
  Пояснение ловушки (чтобы тест и вам было «прозрачно»): orphanRemoval
  и cascade = REMOVE путают, потому что при удалении РОДИТЕЛЯ они
  дают одинаковый результат (f3 = f4 = true), и кажется, что это
  «одно и то же с разными именами». Но это разные триггеры:
  orphanRemoval реагирует на **изменение коллекции** (f2), а
  cascade = REMOVE — только на **операцию remove родителя**
  (f1 = true: вынимание из коллекции его не трогает); и cascade =
  REMOVE — это лишь одна ось каскадов, не «сильное удаление» (f5b).
- Стартовый код (добавить в `OrphanCascadeService`):

```java
    /**
     * Тема 31, задание 10: ловушка — матрица [f1..f6], сценарий
     * S1..S7 — см. tasks/31-orphan-removal-vs-cascade/TASK-10.md.
     */
    public Object[] confusionReport() {
        // TODO: тема 31, задание 10
        throw new UnsupportedOperationException("TASK-10");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t31.TASK10Test#confusionMatrixFacts
```

- Критерий приёмки:
  - тест зелёный;
  - матрица [true, true, true, true, true, false];
  - учёт SQL выдержан во всех восьми проверках (см. текст задания);
  - вы можете объяснить разницу: orphanRemoval срабатывает на
    изменения коллекции (и на удаление родителя), cascade = REMOVE —
    только на em.remove родителя; PERSIST — отдельная ось каскадов.
- Подсказка (не решение):
  стройте матрицу попарно: одна ось — «изменение коллекции»
  (S2/S3), вторая — «em.remove родителя» (S4/S5), третья —
  «persist родителя с transient-ребёнком» (S6/S7); колонки —
  OrphanParent и CascadeParent.
