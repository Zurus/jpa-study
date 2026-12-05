# Задание 04. @Transactional на private-методе: транзакция не создаётся

- Тема: @Transactional: self-invocation
- Difficulty: 4/10
- Что нужно сделать:
  Добавьте в `SelfInvocationService` два метода:
  1. `privateWork(name)` — **private** @Transactional-метод (аннотация
     на месте, видимость — private): тело как у `workInTx` из задания
     02: `isActualTransactionActive()`, попытка `em.persist` новой
     `Category(name)` с catch RuntimeException → simple name; вернуть
     `Object[]{txActive, persistExName}`.
  2. `privateMethodNoTx(name)` — public-метод без `@Transactional`,
     вызывает `privateWork(name)`. Верните его результат.
  Тест проверяет: отчёт — `[false, "TransactionRequiredException"]`;
  в перехваченном SQL 0 INSERT; в БД строки нет.
- Стартовый код:

```java
/**
 * Тема 32, задание 04: private + @Transactional. CGLIB-прокси не может
 * переопределить private-метод, поэтому аннотация на него не
 * распространяется — транзакции нет.
 * Вернуть Object[]{txActive, persistExName}.
 */
@Transactional
private Object[] privateWork(String name) {
    // TODO: тема 32, задание 04
    throw new UnsupportedOperationException("TASK-04");
}

/**
 * Тема 32, задание 04: public-обёртка без @Transactional; внутри —
 * privateWork(name). Вернуть Object[]{txActive, persistExName}.
 */
public Object[] privateMethodNoTx(String name) {
    // TODO: тема 32, задание 04
    throw new UnsupportedOperationException("TASK-04");
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t32.TASK04Test#privateMethodDoesNotCreateTransaction
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт `[false, "TransactionRequiredException"]`;
  - в SQL ни одного INSERT; в БД строки нет.
- Подсказка (не решение):
  Spring AOP строит прокси как подкласс (CGLIB), переопределяя
  public/protected методы; private-методы подкласс переопределять не
  может — вызов к ним идёт в исходном объекте без всяких
  интерцепторов, и аннотация оказывается «мёртвым» кодом. Если
  транзакция нужна — метод должен быть public (или protected/package)
  и вызываться через прокси.
