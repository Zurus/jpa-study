# Задание 09. rollbackFor: откат по checked-исключению

- Тема: @Transactional: self-invocation
- Difficulty: 9/10
- Что нужно сделать:
  Добавьте в `SelfInvocationService` метод `rollbackForChecked(name)`:
  - `@Transactional(rollbackFor = Exception.class)`;
  - `em.persist` новой `Category(name)` + `em.flush`;
  - затем выбросите checked-исключение `new Exception("...")`
    (сигнатура: `throws Exception`).
  Метод ничего не возвращает.
  Тест проверяет: из метода выходит checked-исключение; в SQL один
  INSERT (DML был отправлен до сбоя) — но **в БД строки НЕТ**:
  `rollbackFor` перевесил дефолт задания 08, и прокси откатил
  транзакцию по checked-исключению.
- Стартовый код:

```java
/**
 * Тема 32, задание 09: та же конструкция, что в задании 08, но
 * rollbackFor = Exception.class — теперь checked-исключение
 * откатывает транзакцию, строки в БД нет.
 */
@Transactional(rollbackFor = Exception.class)
public void rollbackForChecked(String name) throws Exception {
    // TODO: тема 32, задание 09
    throw new UnsupportedOperationException("TASK-09");
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t32.TASK09Test#rollbackForRollsBackOnCheckedException
```

- Критерий приёмки:
  - тест зелёный;
  - из метода выходит checked-исключение (не RuntimeException);
  - в SQL один INSERT;
  - **строки в БД нет** (rollbackFor перевесил дефолт).
- Подсказка (не решение):
  сравните 08 и 09 построчно: разный только атрибут аннотации — и
  судьба строки в БД противоположна. `rollbackFor` принимает список
  классов и срабатывает и на подтипы.
