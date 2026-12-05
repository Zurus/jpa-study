# Задание 10. Ловушка: self-invocation и потеря REQUIRES_NEW-транзакции

- Тема: @Transactional: self-invocation
- Difficulty: 10/10
- Что нужно сделать:
  Добавьте в `SelfInvocationService` два метода:
  1. `innerRequiresNew(name)` — `@Transactional(propagation =
     Propagation.REQUIRES_NEW)` public-метод: `em.persist` новой
     `Category(name)` + `em.flush`.
  2. `lostIsolation(outerName, innerName)` — `@Transactional`
     public-метод:
     - `em.persist` новой `Category(outerName)` + `em.flush`;
     - вызовите `innerRequiresNew(innerName)` **через `this`**
       (self-invocation — «изолированную» транзакцию НЕ создавать,
       именно в этом и ловушка);
     - затем выбросите `new RuntimeException(...)` (сбой внешней
       части).
  Метод ничего не возвращает.
  Тест вызывает `lostIsolation` через прокси, перехватывает
  RuntimeException и проверяет: в перехваченном SQL **два** INSERT
  (внешний и «внутренний» — оба flush'нуты до сбоя); в БД **ни
  одной** строки: внешняя транзакция откатилась, а «изолированная»
  строка, которая при настоящем REQUIRES_NEW должна была пережить
  rollback (см. задание 06), откатилась **вместе** с внешней —
  потому что через `this` у неё своей транзакции не было никогда.
- Стартовый код:

```java
/**
 * Тема 32, задание 10: «изолированная» запись — своя физическая
 * транзакция, если вызов прошёл через прокси.
 * persist + flush категории.
 */
@Transactional(propagation = Propagation.REQUIRES_NEW)
public void innerRequiresNew(String name) {
    // TODO: тема 32, задание 10
    throw new UnsupportedOperationException("TASK-10");
}

/**
 * Тема 32, задание 10: внешняя транзакция: persist outerName;
 * this.innerRequiresNew(innerName) (self-invocation — REQUIRES_NEW
 * обойдён); затем RuntimeException.
 */
@Transactional
public void lostIsolation(String outerName, String innerName) {
    // TODO: тема 32, задание 10
    throw new UnsupportedOperationException("TASK-10");
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t32.TASK10Test#selfInvocationLosesRequiresNewTransaction
```

- Критерий приёмки:
  - тест зелёный;
  - из метода транслируется `RuntimeException`;
  - в перехваченном SQL ровно два `insert into categories`;
  - в БД нет **ни** строки `outerName`, **ни** строки `innerName`
    («изолированная» строка не пережила rollback — транзакции у неё
    не было).
- Подсказка (не решение):
  это тихая, без исключений и логов, потеря гарантии: `this.
  innerRequiresNew(...)` выполняется внутри уже открытой внешней
  транзакции, REQUIRES_NEW никуда не «падает» — он просто не
  применяется. Исправление (не требовалось в тесте): вызвать
  `self.innerRequiresNew(...)` через самовнедрённый прокси — тогда
  внутренняя строка переживёт сбой внешней (сравните с заданием 06).
