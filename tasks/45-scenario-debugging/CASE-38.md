# Кейс 38. Soft delete и уникальный email

- Тема: Soft delete и уникальные ограничения (тема 38)
- Difficulty: 8/10
- Сценарий: учётные записи удаляются «логически» (флаг deleted,
  физическая строка остаётся в таблице). Контракт: email —
  UNIQUE-колонка, и после soft delete он должен ОСВОБОЖДАТЬСЯ —
  новый пользователь с тем же email обязан создаваться. Сейчас
  «удалённая» запись продолжает занимать email: UNIQUE-ограничение
  «помнит» tombstone, и создание нового пользователя с тем же
  email падает нарушением уникальности.
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/service/ScenarioAccountService.java`)
  и исправь его, чтобы email, освобождённый soft delete, можно было
  заново занять новым пользователем. Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/example/jpalab/service/ScenarioAccountService.java`):

```java
public void softDelete(Long id) {
    User user = userRepository.findById(id).orElseThrow();
    user.setDeleted(true);
    userRepository.save(user);
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE38Test#emailCanBeReusedAfterSoftDelete
```

- Критерий приёмки:
  - тест зелёный;
  - после soft delete новый пользователь с тем же email создаётся
    (другой id);
  - «удалённая» запись физически остаётся в таблице (deleted = true) —
    ровно один tombstone;
  - email держит ровно один активный пользователь (native-SELECT).
- Подсказка (не решение): UNIQUE-ограничение действует на ВСЕ
  физические строки таблицы — подумай, что должно произойти с
  уникальным значением, когда строка становится tombstone.
