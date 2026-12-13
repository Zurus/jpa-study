# Кейс 31. orphanRemoval vs cascade = REMOVE

- Тема: orphanRemoval vs cascade = REMOVE (тема 31)
- Difficulty: 1/10
- Сценарий: отчёт состоит из секций. Контракт предметной области:
  секция, вынутая из коллекции управляемого отчёта, должна удаляться
  из БД как «сирота» (orphan removal) БЕЗ явного `em.remove`. Сейчас
  маппинг коллекции — `cascade = REMOVE` без orphanRemoval: вынутая
  секция не удаляется, в таблице остаётся «осиротевшая» строка.
- Что нужно сделать: найди баг в маппинге коллекции
  (`src/main/java/com/jpalabbugs/c31/Report31.java`) и исправь его,
  чтобы секция, вынутая из коллекции управляемого отчёта, удалялась из
  БД как сирота. Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/jpalabbugs/c31/Report31.java`):

```java
@OneToMany(mappedBy = "report", cascade = CascadeType.REMOVE)
private List<Section31> sections = new ArrayList<>();
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE31Test#orphanedSectionIsDeletedOnCollectionRemove
```

- Критерий приёмки:
  - тест зелёный;
  - после вынимания секции из коллекции управляемого отчёта её строки
    нет в таблице `case31_section` (native-SELECT);
  - сам отчёт при этом остаётся в таблице `case31_report`.
- Подсказка (не решение): `cascade = REMOVE` отвечает только за
  «удалить детей вместе с родителем» — вынимание строки из коллекции
  обслуживает orphanRemoval; на этом стеке orphan-удаление срабатывает
  только при каскаде PERSIST/MERGE у коллекции (канонический маппинг
  темы 31).
