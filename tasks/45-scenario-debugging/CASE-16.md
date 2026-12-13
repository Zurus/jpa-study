# Кейс 16. @Converter с null

- Тема: @Converter (AttributeConverter) (тема 18)
- Difficulty: 6/10
- Сценарий: служебная заметка `com.jpalabbugs.c16.Note` хранит текст
  через конвертер `NoteTextConverter`: в БД — верхний регистр, в
  приложении — нижний. Заметка может не иметь текста (null) — такие
  строки в БД легальны. Сейчас сохранение заметки без текста
  роняет весь поток: конвертер не готов к null.
- Контекст кейса: тестовый контекст поднимает ТОЛЬКО сущность кейса
  (`com.jpalabbugs.c16.Note`) и свою H2-базу.
- Что нужно сделать: найди баг в
  `src/main/java/com/jpalabbugs/c16/NoteTextConverter.java` и
  исправь его, чтобы null-текст сохранялся как NULL-строка, а
  нормальный текст — по правилу регистра. Тест менять нельзя.
- Стартовый код (дефектное состояние):

```java
@Converter
public class NoteTextConverter implements AttributeConverter<String, String> {

    @Override
    public String convertToDatabaseColumn(String attribute) {
        return attribute.trim().toUpperCase();
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        return dbData.toLowerCase();
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE16Test#noteWithNullTextIsPersistable
```

- Критерий приёмки:
  - тест зелёный;
  - заметка с текстом `"  hello "` лежит в БД как `HELLO`;
  - заметка без текста лежит в БД как NULL.
- Подсказка (не решение): конвертер вызывается и на пути
  сущность → БД, и на пути БД → сущность; вспомни, какое значение
  должно возвращаться из конвертера на «уходе» в БД, когда вход
  null.
