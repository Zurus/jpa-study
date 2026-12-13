# Кейс 14. @Embedded без @Embeddable

- Тема: @Embeddable и @Embedded (тема 18)
- Difficulty: 4/10
- Сценарий: акция каталога `com.jpalabbugs.c14.Promo` хранит цену во
  вложенном типе `Money`: две колонки `amount` / `currency` в таблице
  `case14_promo`. Сейчас вложенный тип не объявлен как embeddable, а
  поле `price` на сущности промаркировано как обычная колонка
  (`@Column`), поэтому маппинг цены сломан: сущность не может быть
  сохранена, контекст кейса не стартует, и тест падает ещё до
  выполнения логики.
- Контекст кейса: тестовый контекст поднимает ТОЛЬКО сущности кейса
  (`com.jpalabbugs.c14.Promo`) и свою H2-базу.
- Что нужно сделать: найди баг в маппинге
  (`src/main/java/com/jpalabbugs/c14/`) и исправь его, чтобы
  `Promo` сохранялся и читался с колонками `amount` / `currency` из
  вложенного типа. Тест менять нельзя.
- Стартовый код (дефектное состояние, фрагменты
  `src/main/java/com/jpalabbugs/c14/Promo.java` и `Money.java`):

```java
@Entity
@Table(name = "case14_promo")
public class Promo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @Column
    private Money price;
}

// Money: обычный POJO (amount, currency), аннотации embeddable нет
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE14Test#promoIsSavedWithEmbeddedPrice
```

- Критерий приёмки:
  - тест зелёный;
  - в таблице `case14_promo` строка акции с `amount = 100.00` и
    `currency = 'USD'`.
- Подсказка (не решение): `@Embedded` маппит только класс, который
  сам объявлен как встраиваемый; вспомни аннотацию, которой это
  объявляется.
