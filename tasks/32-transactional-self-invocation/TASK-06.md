# Задание 06. Propagation.REQUIRES_NEW: создание новой транзакции

- Тема: @Transactional: self-invocation
- Difficulty: 6/10
- Что нужно сделать:
  Добавьте в `SelfInvocationService` метод `requiresNewOwn(name)`:
  - `@Transactional(propagation = Propagation.REQUIRES_NEW)`;
  - зафиксируйте `isActualTransactionActive()`;
  - `em.persist` новой `Category(name)` + `em.flush`;
  - верните флаг (Boolean).
  Тест открывает внешнюю транзакцию (`TransactionTemplate`), внутри
  вызывает ваш метод (внешняя транзакция на время вызова
  **приостанавливается**, метод работает в новой физической), затем
  откатывает внешнюю. Проверка: возвращённый флаг — `true`; в SQL
  ровно один INSERT; после rollback внешней транзакции строка в БД
  **есть** — внутренняя работа закоммичена в собственной транзакции и
  пережила чужой откат (в отличие от задания 05).
- Стартовый код:

```java
/**
 * Тема 32, задание 06: REQUIRES_NEW — всегда своя физическая
 * транзакция, существующая приостанавливается; commit — по возврату
 * метода, независимо от судьбы внешней.
 * persist + flush категории; вернуть isActualTransactionActive().
 */
@Transactional(propagation = Propagation.REQUIRES_NEW)
public Boolean requiresNewOwn(String name) {
    // TODO: тема 32, задание 06
    throw new UnsupportedOperationException("TASK-06");
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t32.TASK06Test#requiresNewCreatesNewTransaction
```

- Критерий приёмки:
  - тест зелёный;
  - возвращённый флаг `true`;
  - ровно один INSERT в перехваченном SQL;
  - после rollback внешней транзакции (из теста) строка в БД **осталась**.
- Подсказка (не решение):
  контраст с заданием 05 — в той же конструкции (внешняя tx из теста +
  один persist + внешний rollback) единственная разница — уровень
  propagation; сравните судьбу строки в БД. Для REQUIRES_NEW Spring
  снимает внешнюю транзакцию с потока, берёт новое соединение и по
  возврату метода коммитит внутреннюю.
