# Кейс 29. LAZY-прокси вместо реального объекта

- Тема: LAZY proxy vs LAZY collection (тема 29)
- Difficulty: 9/10
- Сценарий: `ScenarioProductLookupService.findProductOrNull`
  возвращает товар по id либо `null`, если такого товара нет (по
  результату дальше принимается решение: создать/пропустить). Для
  загрузки используется `em.getReference` — он не читает строку из
  БД, а создаёт LAZY-прокси по первичному ключу, причём и для НЕ
  СУЩЕСТВУЮЩЕГО id. Метод никогда не возвращает `null`: на
  отсутствующий товар приходит «пустой» прокси, и проверка
  `!= null` обманывается. Использование такого прокси вне сессии
  (чтение полей, `toString`) падает `LazyInitializationException`.
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/service/ScenarioProductLookupService.java`)
  и исправь его, чтобы для отсутствующего товара метод возвращал
  `null`, а для существующего — реальную загруженную сущность.
  Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/example/jpalab/service/ScenarioProductLookupService.java`):

```java
@Transactional(readOnly = true)
public Product findProductOrNull(Long id) {
    // getReference не ходит в БД и всегда возвращает прокси (никогда null).
    return em.getReference(Product.class, id);
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE29Test#missingProductReturnsNull
```

- Критерий приёмки:
  - тест зелёный;
  - существующий товар возвращается (не null);
  - для несуществующего id метод возвращает `null`, а не «пустой»
    LAZY-прокси.
- Подсказка (не решение): прокси существует даже для отсутствующей
  строки, а реальной проверки «есть ли строка» нет — выбери форму
  загрузки, которая возвращает `null` для отсутствующей записи.
