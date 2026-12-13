# Кейс 04. @OneToMany без mappedBy (двойное владение)

- Тема: @OneToMany (тема 06)
- Difficulty: 4/10
- Сценарий: склад перекладывает предмет из коробки A в коробку B
  (вынимают из коллекции источника, кладут в коллекцию цели, выставляют
  обратную ссылку). Ожидается, что ссылка на коробку живёт в колонке
  `box_id` таблицы `case04_box_item` и перекладывание выполняется ОДНИМ
  UPDATE: у двунаправленной ассоциации владелец FK — одна сторона,
  вторая сторона — зеркало. Сейчас обе стороны «владеют» ссылкой
  (коллекция без mappedBy при живой обратной `@ManyToOne`-ссылке), и
  Hibernate добавляет в схему лишний артефакт и разбивает
  перекладывание на лишние операции.
- Что нужно сделать: найди баг в маппинге
  (`src/main/java/com/jpalabbugs/c04/Box.java`) и исправь его, чтобы FK
  предмета жила в `case04_box_item.box_id`, джойн-таблицы не было, а
  перекладывание выполнялось одним UPDATE FK. Тест менять нельзя.
- Стартовый код (дефектное состояние, `src/main/java/com/jpalabbugs/c04/Box.java`):

```java
@Entity
@Table(name = "case04_box")
public class Box {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @OneToMany
    private List<BoxItem> items = new ArrayList<>();
    // …
}
```

(`src/main/java/com/jpalabbugs/c04/BoxItem.java` — обратная ссылка:
`@ManyToOne @JoinColumn(name = "box_id") private Box box;`)

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE04Test#reparentingItemMovesFkWithSingleUpdate
```

- Критерий приёмки:
  - тест зелёный;
  - в схеме НЕТ таблицы `case04_box_items` (FK живёт в
    `case04_box_item.box_id`);
  - перекладывание предмета (remove из коллекции A + add в коллекцию B +
    смена обратной ссылки) даёт ровно ОДИН `update case04_box_item`
    (SqlCapture);
  - в БД FK предмета указывает на коробку B (native-SELECT).
- Подсказка (не решение): в двунаправленной ассоциации владелец
  колонки-ссылки один; сделай коллекцию «зеркалом» ссылки, а не
  вторым владельцем FK.
