# Кейс 12. @Version без @EnableJpaAuditing

- Тема: Spring Data JPA Auditing (тема 12)
- Difficulty: 2/10
- Сценарий: проводка бухгалтерского реестра
  `com.jpalabbugs.c12.LedgerEntry` несёт `@Version` и поле
  `updated_at` с `@LastModifiedDate`. `@Version` работает (номер
  версии растёт после UPDATE), но auditing в этом модуле не
  настроен: после реального UPDATE колонка
  `case12_ledger_entry.updated_at` остаётся пустой, хотя по
  контракту модуля она должна заполняться автоматически. Модуль
  «бухгалтерский реестр» живёт в `com.jpalabbugs.c12` и работает в
  изолированном Spring-контексте БЕЗ основного класса приложения —
  всё, что ему нужно, должно быть объявлено в самом модуле (в
  сущности и/или в его конфигурации
  `com.jpalabbugs.c12.LedgerConfig`).
- Что нужно сделать: найди, чего не хватает модулю, и исправь код в
  `src/main/java/com/jpalabbugs/c12/`. Тест менять нельзя.
- Стартовый код (дефектное состояние, фрагменты):

```java
// LedgerEntry (фрагмент): слушателя auditing на сущности нет
@Entity
@Table(name = "case12_ledger_entry")
@Getter
@Setter
public class LedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}

// LedgerConfig: пустая конфигурация модуля
@Configuration
public class LedgerConfig {
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE12Test#versionIncrementsAndAuditingFillsUpdatedAt
```

- Критерий приёмки:
  - тест зелёный;
  - после UPDATE `version` = 1;
  - после UPDATE `updated_at` заполнен (не null).
- Подсказка (не решение): в auditing-цепочке два звена — сущность,
  которая подписана на слушатель `AuditingEntityListener`, и
  «включатель» auditing в конфигурации Spring. В изолированном
  модуле каждое из звеньев должно быть объявлено в самом модуле.
