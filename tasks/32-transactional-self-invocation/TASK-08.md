# Задание 08. Checked-исключение: по умолчанию НЕ откат (коммит)

- Тема: @Transactional: self-invocation
- Difficulty: 8/10
- Что нужно сделать:
  Добавьте в `SelfInvocationService` метод `checkedDefault(name)`:
  - `@Transactional` **без атрибутов** (стандартная аннотация);
  - `em.persist` новой `Category(name)` + `em.flush`;
  - затем выбросите checked-исключение, например
    `throw new Exception("...")` (сигнатура: `throws Exception`).
  Метод ничего не возвращает.
  Тест вызывает метод (рефлексия оборачивает checked-исключение в
  `AssertionError`, само исключение — в `getCause()`), проверяет:
  cause — checked (не RuntimeException); в SQL один INSERT; **в БД
  строка ЕСТЬ** — по умолчанию откатываются только RuntimeException и
  Error, checked-исключение транзакцию **не** откатывает: прокси
  коммитит и транслирует исключение наружу.
- Стартовый код:

```java
/**
 * Тема 32, задание 08: persist + flush, затем checked-исключение.
 * Дефолт @Transactional: rollback только на RuntimeException/Error —
 * здесь транзакция закоммичена, строка в БД есть.
 */
@Transactional
public void checkedDefault(String name) throws Exception {
    // TODO: тема 32, задание 08
    throw new UnsupportedOperationException("TASK-08");
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t32.TASK08Test#checkedExceptionCommitsByDefault
```

- Критерий приёмки:
  - тест зелёный;
  - из метода выходит checked-исключение (не RuntimeException);
  - в SQL один INSERT;
  - **строка в БД закоммичена** (дефолтное правило: checked не
    откатывает).
- Подсказка (не решение):
  это самая частая причина «пропавших откатов» в продакшене: метод
  «сломался» (checked-исключение ушло в лог и наверх), а данные —
  записались. Дефолт правил Spring: rollback только на unchecked.
