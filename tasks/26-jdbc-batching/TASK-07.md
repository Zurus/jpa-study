# Задание 07. order_updates: UPDATE сгруппированы по таблицам
- Тема: JDBC batching и saveAll()
- Difficulty: 7/10
- Что нужно сделать:
Добавьте в `JdbcBatchingService` метод `int bumpAllInterleaved(int n)`.
В одной транзакции (`TransactionTemplate`) загрузите все заметки
(`noteRepository.findAll()`) и все движения (`moveRepository.findAll()`)
— по n штук — и в цикле по i от 0 до n-1 чередуемо правьте:
`notes.get(i).setText(notes.get(i).getText() + "+")` и
`moves.get(i).setDelta(moves.get(i).getDelta() + 1)`; верните
число обновлённых строк (2n). Тест предварительно сохранит
по 5 заметок и движений, запустится в контексте с
`spring.jpa.properties.hibernate.order_updates=true` и проверит,
что в перехваченном SQL 5 UPDATE `stock_notes` и 5 UPDATE
`stock_moves` лежат ДВУМЯ ЦЕЛЬНЫМИ БЛОКАМИ (один переход между
таблицами), а не чередуются (тогда переходов было бы 9).
- Стартовый код:
```java
    // TODO: тема 26, задание 07
    // int bumpAllInterleaved(int n)
    // одна транзакция: notes = noteRepository.findAll(),
    // moves = moveRepository.findAll(); for i = 0..n-1:
    //   notes.get(i).setText(notes.get(i).getText() + "+");
    //   moves.get(i).setDelta(moves.get(i).getDelta() + 1);
    // вернуть 2*n
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t26.TASK07Test#orderUpdatesGroupsByTable
```
- Критерий приёмки:
Тест проходит: метод вернул 10; в перехваченном SQL 5 выражений
`update stock_notes` и 5 выражений `update stock_moves`, и в их
последовательности ровно ОДНО переключение таблицы — order_updates
собрал UPDATE по таблицам; данные в БД изменены.
- Подсказка (не решение):
`order_updates` работает так же, как `order_inserts`, но для
EntityUpdateAction: при flush очередь UPDATE сортируется по
персистеру. Заметьте отличие от INSERT-сценария: без флага
UPDATE и так уходят «по сущности» (persistence context хранит
dirty-объекты по типу), а чередование, которое вы создаёте в
коде, влияет на порядок внутри этого хранилища — флаг именно
его и переупорядочивает.
