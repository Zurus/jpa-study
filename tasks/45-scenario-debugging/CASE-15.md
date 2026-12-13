# Кейс 15. @Inheritance без @DiscriminatorColumn

- Тема: @Inheritance и стратегии наследования (тема 17)
- Difficulty: 5/10
- Сценарий: иерархия документов (SINGLE_TABLE, таблица
  `case15_doc`): корень `Doc` и подклассы `PdfDoc` / `OdtDoc`.
  Отчётная схема фиксирует колонку-дискриминатор `doctype` со
  значениями `PDF` / `ODT` (BI читает её напрямую). Сейчас Hibernate
  сам придумывает имя колонки и значения, поэтому отчётная схема
  не совпадает: колонки `doctype` в таблице нет.
- Контекст кейса: тестовый контекст поднимает ТОЛЬКО сущности кейса
  (`com.jpalabbugs.c15.Doc` + подклассы) и свою H2-базу.
- Что нужно сделать: найди баг в маппинге наследования
  (`src/main/java/com/jpalabbugs/c15/`) и исправь его, чтобы
  дискриминатор жил в колонке `doctype` со значениями
  `PDF` / `ODT`. Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/jpalabbugs/c15/Doc.java`):

```java
@Entity
@Table(name = "case15_doc")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@Getter
@Setter
@NoArgsConstructor
public abstract class Doc {
    // id, title
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE15Test#singleTableHierarchyUsesFixedDiscriminatorColumn
```

- Критерий приёмки:
  - тест зелёный;
  - у таблицы `case15_doc` есть колонка `doctype`;
  - полиморфный запрос по корню возвращает оба подкласса с
    правильными полями;
  - для PDF-документа значение в `doctype` = `PDF`.
- Подсказка (не решение): и имя колонки, и значения
  дискриминатора задаются одной аннотацией, которая должна стоять
  на корне иерархии.
