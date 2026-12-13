# Кейс 27. Soft delete без @Where

- Тема: Soft delete (тема 27)
- Difficulty: 7/10
- Сценарий: документы удаляются «логически» — флагом `deleted`.
  Контракт: удалённые документы (`deleted = true`) невидимы для
  обычных JPQL-запросов и `em.find` — их должен отфильтровать маппинг
  уровня сущности, а не каждая команда по отдельности. Сейчас
  фильтрации нет: JPQL-запрос возвращает и «удалённые» документы
  вместе с активными. Физические строки при этом в таблице остаются
  (native-запросы видят обе — это правильно).
- Что нужно сделать: найди баг в маппинге
  (`src/main/java/com/jpalabbugs/c27/Case27Document.java`) и исправь
  его, чтобы «удалённые» строки были скрыты от JPQL и `em.find`, но
  продолжали физически храниться в таблице. Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/jpalabbugs/c27/Case27Document.java`):

```java
@Entity
@Table(name = "case27_document")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Case27Document {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "case27_doc_seq")
    @SequenceGenerator(name = "case27_doc_seq", sequenceName = "case27_doc_seq", allocationSize = 50)
    private Long id;

    @Column(nullable = false, length = 40)
    private String name;

    @Column(nullable = false)
    private boolean deleted;
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE27Test#softDeletedRowsAreHiddenFromQueries
```

- Критерий приёмки:
  - тест зелёный;
  - обе строки (активная и «удалённая») физически хранятся в таблице
    (native-count = 2);
  - JPQL-запрос возвращает только активный документ.
- Подсказка (не решение): фильтр по флагу должен подставляться во все
  JPA-загрузки на уровне маппинга сущности — ищи аннотацию, которая
  добавляет условие к SELECT-ам Hibernate (в native она не действует).
