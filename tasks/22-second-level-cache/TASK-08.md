# Задание 08. Стратегия конкурентности TRANSACTIONAL
- Тема: second-level cache
- Difficulty: 8/10
- Что нужно сделать:
Смените стратегию конкурентности `@Cache` на `Book` (и на поле
`genres`) с `READ_WRITE` на `CacheConcurrencyStrategy.TRANSACTIONAL`.
Тест проверяет выборку через мета-модель: `EntityPersister` сущности
`Book` должен иметь кэширование и `AccessType.TRANSACTIONAL`, а
кэширование при этом продолжать работать (первый `findById` — 1
SELECT, второй в новой транзакции — 0 SQL).
- Стартовый код:
```java
// Book.java — TODO: сменить usage на TRANSACTIONAL (сущность и genres)
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE) // → TRANSACTIONAL
@Entity
@Table(name = "books")
public class Book { ...
    @Cache(usage = CacheConcurrencyStrategy.READ_WRITE) // → TRANSACTIONAL
    @ElementCollection(fetch = FetchType.LAZY)
    ...
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t22.TASK08Test#transactionalConcurrencyStrategyIsConfigured
```
- Критерий приёмки:
Тест проходит: `EntityPersister.hasCache()` — true,
`getCacheAccessStrategy().getAccessType()` — `TRANSACTIONAL`,
повторный `findById` в новой транзакции — 0 SQL.
- Подсказка (не решение):
Стратегия конкурентности описывает, как кэш ведёт себя при
одновременном чтении/записи несколькими приложениями.
TRANSACTIONAL — самая строгая: гарантирует актуальность, но требует,
чтобы все доступы шли в рамках транзакции; подходит, когда запись
редкая и важна консистентность. Проверить её можно через
`SessionFactoryImplementor -> getRuntimeMetamodels() ->
getMappingMetamodel() -> getEntityDescriptor(имя)`.
