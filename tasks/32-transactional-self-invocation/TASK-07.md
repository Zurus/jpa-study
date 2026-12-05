# Задание 07. RuntimeException внутри @Transactional: rollback

- Тема: @Transactional: self-invocation
- Difficulty: 7/10
- Что нужно сделать:
  Добавьте в `SelfInvocationService` метод `runtimeRollback(name)`:
  - `@Transactional` (без атрибутов);
  - `em.persist` новой `Category(name)` + `em.flush` (DML уходит в БД
    до сбоя);
  - затем выбросите `new RuntimeException(...)` (любой unchecked).
  Метод ничего не возвращает.
  Тест вызывает метод через прокси, перехватывает RuntimeException и
  проверяет: в перехваченном SQL INSERT **присутствует** (DML был
  отправлен до исключения) — но в БД строки **нет**: прокси перехватил
  unchecked-исключение, пометил транзакцию на rollback, и отправленный
  INSERT откатился.
- Стартовый код:

```java
/**
 * Тема 32, задание 07: persist + flush, затем RuntimeException.
 * Профи: INSERT уходит в БД, но транзакция откатывается — строки
 * в БД нет.
 */
@Transactional
public void runtimeRollback(String name) {
    // TODO: тема 32, задание 07
    throw new UnsupportedOperationException("TASK-07");
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t32.TASK07Test#runtimeExceptionRollsBackTransaction
```

- Критерий приёмки:
  - тест зелёный;
  - из метода транслируется `RuntimeException`;
  - в перехваченном SQL ровно один `insert into categories` (DML был
    выполнен и откатился);
  - в БД строки нет.
- Подсказка (не решение):
  «откат» не стирает SQL-историю: PreparedStatement уже был
  подготовлен и отправлен (flush), а `connection.rollback()` лишь
  отменяет его эффект в БД. Именно поэтому INSERT виден в перехваченном
  SQL, но не виден в данных.
