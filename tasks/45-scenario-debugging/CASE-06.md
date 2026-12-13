# Кейс 06. @OneToMany без cascade

- Тема: @OneToMany, каскады (тема 06)
- Difficulty: 6/10
- Сценарий: создаётся новый плейлист сразу со своими треками (у треков
  уже выставлена обратная ссылка на плейлист). Сервис сохраняет только
  плейлист — `em.persist(playlist)` — и ожидает, что треки сохранятся
  вместе с ним. Фактически persist «успешно» завершается, но треки
  тихо теряются: в коллекции оказались transient-треки, которых никто
  не сохраняет, и обратная ссылка их не спасает.
- Что нужно сделать: найди баг в маппинге
  (`src/main/java/com/jpalabbugs/c06/Playlist.java`) и исправь его, чтобы
  `em.persist(playlist)` сохранил плейлист вместе с новыми треками.
  Тест менять нельзя.
- Стартовый код (дефектное состояние, `src/main/java/com/jpalabbugs/c06/Playlist.java`):

```java
@Entity
@Table(name = "case06_playlist")
public class Playlist {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @OneToMany(mappedBy = "playlist")
    private List<Track> tracks = new ArrayList<>();
    // …
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE06Test#playlistIsSavedTogetherWithItsTracks
```

- Критерий приёмки:
  - тест зелёный;
  - `em.persist(playlist)` + flush выполняются без исключений;
  - обоим трекам назначены id;
  - обе строки треков есть в таблице `case06_track` с FK на плейлист
    (native-SELECT).
- Подсказка (не решение): persist родителя распространяется на детей
  только если маппинг об этом говорит — добавь в `@OneToMany` нужный
  атрибут каскада.
