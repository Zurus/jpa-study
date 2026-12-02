# Задание 06. order_inserts: INSERT сгруппированы по таблицам
- Тема: JDBC batching и saveAll()
- Difficulty: 6/10
- Что нужно сделать:
Добавьте в `JdbcBatchingService` метод `int saveInterleaved(int n)`.
В одной транзакции (`TransactionTemplate`) в цикле по i от 0 до n-1
чередуемо сохраняйте: сначала `noteRepository.save(StockNote.of("T26-06 note " + i))`,
затем `moveRepository.save(StockMove.of("T26-06", i))`; верните
число сохранённых строк (2n). Тест запускается в контексте с
`spring.jpa.properties.hibernate.order_inserts=true`
(батчинг при этом НЕ включён — каждое INSERT отдельным SQL) и
проверяет, что в перехваченном SQL 5 INSERT `stock_notes` и
5 INSERT `stock_moves` лежат ДВУМЯ ЦЕЛЬНЫМИ БЛОКАМИ по таблицам
(один переход между таблицами в последовательности), а не
чередуются N M N M N M N M N M (тогда переходов было бы 9).
- Стартовый код:
```java
    // TODO: тема 26, задание 06
    // int saveInterleaved(int n)
    // одна транзакция: for i = 0..n-1:
    //   noteRepository.save(StockNote.of("T26-06 note " + i));
    //   moveRepository.save(StockMove.of("T26-06", i));
    // вернуть 2*n
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t26.TASK06Test#orderInsertsGroupsByTable
```
- Критерий приёмки:
Тест проходит: в БД по 5 строк в `stock_notes` и `stock_moves`;
в перехваченном SQL 5 выражений `insert into stock_notes` и 5
выражений `insert into stock_moves`, и в их последовательности
ровно ОДНО переключение таблицы (N...NM...M) — order_inserts
собрал INSERT по таблицам.
- Подсказка (не решение):
Без флага SQL шёл бы в порядке persist (заметка, движение,
заметка, движение...). `order_inserts=true` заставляет ActionQueue
при flush СОРТИРОВАТЬ очередь INSERT: действия группируются по
персистеру (таблице), чтобы батчи из однородных INSERT получились
настолько длинными, насколько возможно. Порядок persist в коде
при этом не меняется — меняется только момент выгрузки в SQL.
