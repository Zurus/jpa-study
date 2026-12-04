# Задание 07. Money в одной текстовой колонке

- Тема: Embedded-типы и конвертеры
- Difficulty: 7/10
- Что нужно сделать:
Создать конвертер
`MoneyTextConverter implements AttributeConverter<Money, String>`
(любой пакет в `src/main`): `Money` → строка вида
`"сумма валюта"` через один пробел (например, `"42.50 USD"`),
строка → `Money` обратно.

Добавить в `com.example.jpalab.entity.Offer` поле
`total` типа `Money` и применить к нему конвертер через
`@Convert` (колонка — `total`).

Внимание: это НЕ `@Embedded` — `Money` здесь занимает ровно
одну текстовую колонку, а не две.
- Стартовый код:
```java
// TODO: создать класс MoneyTextConverter (AttributeConverter<Money, String>)
// + новое поле total в Offer с @Convert (см. «Что нужно сделать»)
```
- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t18.TASK07Test#converterStoresMoneyInSingleColumn
```

- Критерий приёмки:

- для сохранённого `Offer` с `total = Money(42.50, USD)` в
  колонке `offer.total` лежит строка `"42.50 USD"`;
- в таблице `OFFER` ровно одна колонка `TOTAL`.

- Подсказка (не решение):

`AttributeConverter` может маппить и целый объект в одну
колонку — JPA передаёт в него Java-тип поля, а не колонку.
