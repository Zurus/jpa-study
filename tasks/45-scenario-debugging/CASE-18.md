# Кейс 18. @ElementCollection без @CollectionTable

- Тема: @ElementCollection (тема 15)
- Difficulty: 8/10
- Сценарий: тикет техподдержки `com.jpalabbugs.c18.Ticket` несёт
  метки (элементная коллекция). По договору с BI метки лежат в
  таблице `case18_label_values` (колонки: `ticket_id`,
  `label_value`). Сейчас Hibernate складывает метки в свою
  «умолчательную» таблицу, и BI-таблица остаётся пустой: отчёт
  «метки тикета» не находит ни одной строки.
- Контекст кейса: тестовый контекст поднимает ТОЛЬКО сущность кейса
  (`com.jpalabbugs.c18.Ticket`) и свою H2-базу.
- Что нужно сделать: найди баг в маппинге коллекции
  (`src/main/java/com/jpalabbugs/c18/Ticket.java`) и исправь его,
  чтобы метки лежали в `case18_label_values`. Тест менять нельзя.
- Стартовый код (дефектное состояние, фрагмент):

```java
@Entity
@Table(name = "case18_ticket")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String title;

    @ElementCollection
    @Builder.Default
    private Set<String> labels = new LinkedHashSet<>();
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE18Test#labelsGoToContractualTable
```

- Критерий приёмки:
  - тест зелёный;
  - в таблице `case18_label_values` по `ticket_id` строки с
    `label_value` = `RED` и `BLUE`.
- Подсказка (не решение): имя таблицы для элементной коллекции
  задаётся отдельно от имени таблицы сущности; вспомни аннотацию,
  которая связывает коллекцию с её таблицей и колонками.
