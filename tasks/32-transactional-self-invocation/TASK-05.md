# Задание 05. Propagation.REQUIRED: присоединение к существующей

- Тема: @Transactional: self-invocation
- Difficulty: 5/10
- Что нужно сделать:
  Добавьте в `SelfInvocationService` метод `requiredJoins(name)`:
  - `@Transactional(propagation = Propagation.REQUIRED)`;
  - зафиксируйте `isActualTransactionActive()`;
  - `em.persist` новой `Category(name)` + `em.flush`;
  - верните флаг (Boolean).
  Тест открывает внешнюю транзакцию (`TransactionTemplate` из
  `PlatformTransactionManager`), внутри вызывает ваш метод, затем
  помечает внешнюю на rollback (`setRollbackOnly`). Проверка:
  возвращённый флаг — `true` (внутри открытой транзакции метод
  **присоединился** к ней, а не открыл свою); в SQL ровно один INSERT;
  после rollback внешней транзакции строка в БД **нет** — метод не
  коммитил ничего сам и умер вместе с чужой транзакцией.
- Стартовый код:

```java
/**
 * Тема 32, задание 05: REQUIRED — если транзакция уже есть,
 * присоединиться к ней (без собственного commit).
 * persist + flush категории; вернуть isActualTransactionActive().
 */
@Transactional(propagation = Propagation.REQUIRED)
public Boolean requiredJoins(String name) {
    // TODO: тема 32, задание 05
    throw new UnsupportedOperationException("TASK-05");
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t32.TASK05Test#requiredJoinsExistingTransaction
```

- Критерий приёмки:
  - тест зелёный;
  - возвращённый флаг `true`;
  - ровно один INSERT в перехваченном SQL;
  - после rollback внешней транзакции (из теста) строки в БД нет.
- Подсказка (не решение):
  REQUIRED — дефолт: «транзакция нужна; если уже есть — бери её».
  Отличить «присоединился» от «открыл свою» снаружи можно только по
  судьбе данных: своя транзакция закоммитится сама и переживёт чужой
  rollback, присоединённая — откатится вместе с ним.
