# Задание 03. Внешний (через прокси) вызов: транзакция создаётся

- Тема: @Transactional: self-invocation
- Difficulty: 3/10
- Что нужно сделать:
  Добавьте в `SelfInvocationService` метод `proxyVsSelf(proxyName,
  selfName)` (public, без `@Transactional`):
  1. вызовите `workInTx(proxyName)` **через самовнедрённый прокси**
     (`self.workInTx(...)`) — внешний по отношению к объекту вызов,
     аннотация применяется;
  2. вызовите `workInTx(selfName)` через `this` (self-invocation, как
     в задании 02) — аннотация обойдена.
  3. Верните `Object[]{proxyTxActive, proxyExName, selfTxActive,
     selfExName}` (Boolean, String, Boolean, String) — по два
     компонента отчёта `workInTx` из каждого пути.
  Ожидаемый отчёт: `[true, null, false, "TransactionRequiredException"]`.
  Тест проверяет отчёт; в перехваченном SQL ровно один
  `insert into categories` (путь через прокси); в БД строка
  `proxyName` есть, строки `selfName` нет.
- Стартовый код:

```java
/**
 * Тема 32, задание 03: тот же workInTx — двумя способами:
 * self.workInTx(proxyName)  — через прокси (есть транзакция);
 * this.workInTx(selfName)   — self-invocation (транзакции нет).
 * Вернуть Object[]{proxyTxActive, proxyExName, selfTxActive, selfExName}.
 */
public Object[] proxyVsSelf(String proxyName, String selfName) {
    // TODO: тема 32, задание 03
    throw new UnsupportedOperationException("TASK-03");
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t32.TASK03Test#externalCallThroughProxyCreatesTransaction
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт `[true, null, false, "TransactionRequiredException"]`;
  - ровно один INSERT в SQL; в БД строка прокси-пути есть, строка
    self-пути нет.
- Подсказка (не решение):
  поля `self` (из стартового кода задания 01) и `this` указывают на
  «одну и ту же» логику, но только `self` — это прокси Spring: вызов
  через него проходит через транзакционный интерцептор точно так же,
  как вызов из другого бина.
