# Задание 03. Доказательство режима: Session.getLockMode

- Тема: Пессимистичная блокировка
- Difficulty: 3/10
- Что нужно сделать:
Артефакт не нужен — используются методы заданий 01 и 02
(`findByNamePessimisticWrite` и `findByNamePessimisticRead`).

Научиться «видеть» режим блокировки из кода: внутри открытой
транзакции получить сессию (`entityManager.unwrap(Session.class)`)
и вызвать `getLockMode(entity)` для сущности, загруженной тремя
способами:

1. через `findByNamePessimisticWrite` (задание 01);
2. через `findByNamePessimisticRead` (задание 02);
3. обычным `findById` — контрольный случай.

Запомнить, что возвращает `getLockMode` в каждом случае (в Hibernate 6.4
это `jakarta.persistence.LockModeType`), и убедиться, что режимы
различаются: два блокирующих поиска дают пессимистичные режимы, а
обычный `findById` — оптимистичный.
- Стартовый код:
```java
// артефакт студента не нужен: используются методы заданий 01 и 02
// (findByNamePessimisticWrite / findByNamePessimisticRead)
```
- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t20.TASK03Test#sessionReportsPessimisticModesForLockedFinds
```

- Критерий приёмки:

- сущность, загруженная через `findByNamePessimisticWrite`, в сессии
  имеет режим `PESSIMISTIC_WRITE`;
- через `findByNamePessimisticRead` — `PESSIMISTIC_READ`;
- через обычный `findById` — `OPTIMISTIC` (контроль: без `@Lock`
  сессия строку не блокирует);
- проверка режима выполняется внутри той же транзакции, что и загрузка
  (после commit постоянный контекст закрыт).

- Подсказка (не решение):

Один и тот же `EntityManager` (прокси из `@PersistenceContext`) внутри
`TransactionTemplate.execute` — это и есть рабочая сессия транзакции:
репозиторий и тест используют один постоянный контекст, поэтому
`getLockMode` видит режим, поставленный `@Lock`.
