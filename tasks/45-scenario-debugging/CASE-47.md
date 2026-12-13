# Кейс 47. Auditing без @EnableJpaAuditing

- Тема: Auditing: включение в конфигурации модуля (тема 12)
- Difficulty: 7/10
- Сценарий: запись аудита платёжного шлюза
  (`Case47AuditEntry`) несёт `@Version` и поле `updated_at` с
  `@LastModifiedDate`. `@Version` работает (номер версии растёт
  после UPDATE), но auditing в этом модуле не включён: после
  реального UPDATE колонка `case47_audit_entry.updated_at`
  остаётся пустой. Модуль «платёжный шлюз» живёт в
  `com.jpalabbugs.c47`, и контекст кейса собирается БЕЗ
  основного класса приложения: всё, что модулю нужно, должно
  быть объявлено в его конфигурации (`Case47Config`).
- Что нужно сделать: найди, чего не хватает модулю, и исправь
  код в `src/main/java/com/jpalabbugs/c47/`, чтобы после
  реального UPDATE колонка `updated_at` заполнялась именно
  конфигурацией самого модуля. Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/jpalabbugs/c47/Case47Config.java`):

```java
@Configuration
public class Case47Config {
}
```

  (у сущности `Case47AuditEntry` слушатель
  `AuditingEntityListener`, `@Version` и `@LastModifiedDate`
  уже объявлены)

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE47Test#auditUpdatedAtIsFilledAfterStatusChange
```

- Критерий приёмки:
  - тест зелёный;
  - контекст модуля содержит собственный `AuditingHandler`
    (тест проверяет именно модульный контекст, а не
    «просачивание» настроек из основного приложения);
  - после смены статуса `version` = 1, а `updated_at` заполнен
    (native-SELECT).
- Подсказка (не решение): слушатель у сущности уже есть —
  проверь, объявлено ли ВКЛЮЧЕНИЕ auditing в том классе
  конфигурации, который реально собирает контекст кейса.
