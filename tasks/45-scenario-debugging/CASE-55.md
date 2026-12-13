# Кейс 55. Soft delete и restore

- Тема: Soft delete с restore (тема 27)
- Difficulty: 5/10
- Сценарий: пользователи удаляются «логически» — UPDATE флага
  `deleted` (строка остаётся в таблице). Restore обязан вернуть
  ТЕ ЖУЮ строку: тот же id, один единственный email в таблице,
  `deleted = false`. Сейчас restore создаёт «восстановленную
  копию» — новую строку с теми же уникальными email/username:
  дубль строки и нарушение UNIQUE по email, операция роняется
  исключением целостности.
- Что нужно сделать: восстанавливай пользователя снятием флага
  `deleted` с той же строки, а не созданием копии. Тест менять
  нельзя.
- Дефектный стартовый код:
  - `src/main/java/com/example/jpalab/service/ScenarioUserRestoreService.java`

  ```java
  @Transactional
  public Long restoreByEmail(String email) {
      User user = userRepository.findByEmail(email).stream().findFirst()
              .orElseThrow(() -> new IllegalStateException("нет пользователя с email: " + email));
      // Баг: вместо «снятия метки» с найденной строки создаётся
      // «восстановленная копия» — новая строка с теми же
      // уникальными email/username (дубль и нарушение UNIQUE).
      User restored = new User(user.getEmail(), user.getUsername());
      restored.setDeleted(false);
      return userRepository.save(restored).getId();
  }
  ```
- Тест для проверки:
  ```bash
  mvn -Dtest=com.example.jpalab.tasks.t45.CASE55Test#restoreReturnsSameRow
  ```
- Критерий приёмки:
  - тест зелёный;
  - restore возвращает тот же id, что и у логически удалённой
    строки;
  - в таблице ровно одна строка с этим email (дубля нет);
  - флаг `deleted` снят (false).
- Подсказка (не решение): soft delete обратим именно потому, что
  строка не удаляется — restore должен делать ровно обратный
  UPDATE той же строки (тот же id), а не вставлять новую (см. тему
  38: при hard delete email «освобождается», при soft delete —
  нет).
