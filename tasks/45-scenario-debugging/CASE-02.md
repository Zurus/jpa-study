# Кейс 02. Неправильный @GeneratedValue

- Тема: Жизненный цикл Entity, генерация id (тема 11)
- Difficulty: 2/10
- Сценарий: сервис выпускает ваучеры с сквозной нумерацией. Аудит
  требует: первый выпущенный ваучер — номер 1, следующий — номер 2.
  Фактически первый выпущенный ваучер получает номер 50, следующий — 51:
  параметры генератора id настроены неверно.
- Что нужно сделать: найди баг в генерации id
  (`src/main/java/com/jpalabbugs/c02/Voucher.java`) и исправь его, чтобы
  нумерация шла 1, 2, 3, … Тест менять нельзя.
- Стартовый код (дефектное состояние, `src/main/java/com/jpalabbugs/c02/Voucher.java`):

```java
@Entity
@Table(name = "case02_voucher")
public class Voucher {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "voucher_seq")
    @SequenceGenerator(name = "voucher_seq", sequenceName = "voucher_seq",
                       allocationSize = 50, initialValue = 50)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;
    // …
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE02Test#voucherNumberingStartsFromOne
```

- Критерий приёмки:
  - тест зелёный;
  - первый сохранённый ваучер получает id = 1;
  - второй — id = 2;
  - обе строки есть в таблице `case02_voucher` (native-SELECT).
- Подсказка (не решение): посмотри, с какого номера начинается
  нумерация при первом обращении к генератору, — ответ в параметрах
  `@SequenceGenerator`.
