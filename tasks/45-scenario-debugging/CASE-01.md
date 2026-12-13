# Кейс 01. Entity без @Id

- Тема: Жизненный цикл Entity (тема 11)
- Difficulty: 1/10
- Сценарий: приложение принимает отзыв клиента и возвращает его id
  заказчику. Интеграционный прогон падает: сохранение отзыва невозможно,
  контейнер Hibernate не может сопоставить сущность с таблицей —
  первичный ключ в маппинге не объявлен.
- Что нужно сделать: найди баг в маппинге сущности
  `src/main/java/com/jpalabbugs/c01/Feedback.java` и исправь его, чтобы отзыв
  сохранялся и получал сгенерированный id. Тест менять нельзя.
- Стартовый код (дефектное состояние, `src/main/java/com/jpalabbugs/c01/Feedback.java`):

```java
@Entity
@Table(name = "case01_feedback")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Feedback {

    // первичный ключ отзыва
    private Long id;

    @Column(nullable = false, length = 200)
    private String text;
    // …
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE01Test#feedbackIsSavedWithGeneratedId
```

- Критерий приёмки:
  - тест зелёный;
  - `em.persist` + `em.flush` на `Feedback` выполняются без исключений;
  - у сохранённого отзыва id назначен (не null);
  - строка отзыва есть в таблице `case01_feedback` (native-SELECT).
- Подсказка (не решение): персист-способная сущность обязана объявить
  идентификатор — посмотри на поле `id`.
