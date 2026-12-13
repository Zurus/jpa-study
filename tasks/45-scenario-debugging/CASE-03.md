# Кейс 03. @ManyToOne без @JoinColumn

- Тема: @ManyToOne (тема 05)
- Difficulty: 3/10
- Сценарий: сервис выставил клиенту счёт. В продакшене колонка-ссылка на
  клиента в таблице `case03_invoice` — `customer_ref`: имя зафиксировано
  в миграциях старее кода и используется BI-отчётами. Hibernate сам
  подберёл имя FK-колонки, и теперь приложение пишет внешнюю ссылку не в
  ту колонку, что ожидает схема.
- Что нужно сделать: найди баг в маппинге
  (`src/main/java/com/jpalabbugs/c03/Invoice.java`) и исправь его, чтобы FK
  счёта на клиента записывалась в колонку `customer_ref`. Тест менять
  нельзя.
- Стартовый код (дефектное состояние, `src/main/java/com/jpalabbugs/c03/Invoice.java`):

```java
@Entity
@Table(name = "case03_invoice")
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @ManyToOne
    private Customer customer;
    // …
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE03Test#invoiceReferencesCustomerByLegacyColumn
```

- Критерий приёмки:
  - тест зелёный;
  - в таблице `case03_invoice` (INFORMATION_SCHEMA) колонка
    `customer_ref` присутствует;
  - сохранённый счёт ссылается на сохранённого клиента (FK в
    `customer_ref` = id клиента, native-SELECT).
- Подсказка (не решение): без явного указания колонки Hibernate
  выводит её имя сам — сверь фактическое имя колонки с требованиями
  схемы.
