# Задание 09. Переопределение с атрибутами колонки

- Тема: Embedded-типы и конвертеры
- Difficulty: 9/10
- Что нужно сделать:
Расширить переопределение `basePrice.currency`
(задание 02) в `com.example.jpalab.entity.Offer`: колонка
`base_currency` должна быть VARCHAR(3) и NOT NULL — через
`@Column(name = "base_currency", length = 3, nullable = false)`
внутри `@AttributeOverride`.

Остальные переопределения темы (задания 02–03, 08) остаются
без изменений.
- Стартовый код:
```java
// com.example.jpalab.entity.Offer — расширить @AttributeOverrides у basePrice
// (base_currency: VARCHAR(3) NOT NULL, см. «Что нужно сделать»)
```
- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t18.TASK09Test#attributeOverrideCarriesColumnAttributes
```

- Критерий приёмки:

- в `INFORMATION_SCHEMA.COLUMNS` для таблицы `OFFER` колонка
  `BASE_CURRENCY`: `CHARACTER_MAXIMUM_LENGTH = 3` и
  `IS_NULLABLE = 'NO'`;
- все прежние задания темы 18 остаются зелёными.

- Подсказка (не решение):

`@AttributeOverride` несёт не только имя: вложенный `@Column`
передаёт length, precision, scale, nullable — всё, что
обычно ставится на поле сущности.
