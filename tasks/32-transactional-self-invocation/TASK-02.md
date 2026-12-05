# Задание 02. Self-invocation: this.вызов — транзакция не создаётся

- Тема: @Transactional: self-invocation
- Difficulty: 2/10
- Что нужно сделать:
  Добавьте в `SelfInvocationService` два метода:
  1. `workInTx(name)` — `@Transactional` public-метод-помощник:
     - зафиксируйте `isActualTransactionActive()`;
     - попробуйте `em.persist` новой `Category(name)`; если persist
       бросает RuntimeException — поймайте его и запомните simple name
       класса (успех — null);
     - верните `Object[]{txActive, persistExName}`
       (Boolean, String).
  2. `selfInvocationNoTx(name)` — public-метод **без** `@Transactional`,
     который вызывает `this.workInTx(name)` (прямой вызов метода
     того же класса — self-invocation). Верните его результат.
  Тест проверяет: отчёт — `[false, "TransactionRequiredException"]`;
  в перехваченном SQL 0 INSERT; в БД строки нет.
- Стартовый код:

```java
/**
 * Тема 32, задание 02: @Transactional-помощник. При вызове через
 * прокси — транзакция есть и persist проходит (exName = null);
 * при self-invocation (this.) — транзакции нет и persist бросает
 * TransactionRequiredException.
 * Вернуть Object[]{txActive, persistExName}.
 */
@Transactional
public Object[] workInTx(String name) {
    // TODO: тема 32, задание 02
    throw new UnsupportedOperationException("TASK-02");
}

/**
 * Тема 32, задание 02: без @Transactional; внутри — this.workInTx(name).
 * Вернуть Object[]{txActive, persistExName}.
 */
public Object[] selfInvocationNoTx(String name) {
    // TODO: тема 32, задание 02
    throw new UnsupportedOperationException("TASK-02");
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t32.TASK02Test#selfInvocationDoesNotCreateTransaction
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт `[false, "TransactionRequiredException"]`;
  - в SQL ни одного INSERT; в БД строки нет.
- Подсказка (не решение):
  `this.workInTx(name)` — это обычный вызов метода внутри объекта;
  Spring-прокси не знает о нём и не оборачивает транзакцией. Проверить
  можно прямо в теле: `isActualTransactionActive()` скажет, что
  транзакции нет, а `em.persist` без транзакции — исключением.
