# Задание 01. Сохранить Offer с вложенным Money

- Тема: Embedded-типы и конвертеры
- Difficulty: 1/10
- Что нужно сделать:
Добавить метод в `com.example.jpalab.service.OfferService`:

Метод создаёт `Offer` с переданными `name`, `basePrice`
(`Money` — `@Embeddable`) и `status`, сохраняет его и возвращает
объект с назначенным `id`.
- Стартовый код:
```java
public Offer saveOffer(String name, Money basePrice, ProductStatus status) {
    // TODO
}
```
- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t18.TASK01Test#saveOfferRoundTripsEmbeddedPrice
```

- Критерий приёмки:

- возвращаемый объект — `Offer` с непустым `id`;
- после `em.clear()` и `find(Offer.class, id)` читаются
  переданные `name`, `basePrice.amount`, `basePrice.currency`
  и `status`;
- в таблице `offer` есть ровно одна строка для этого `id`.

- Подсказка (не решение):

`@Embedded` не требует отдельной таблицы: поля вложенного типа
просто пишутся в колонки таблицы сущности, в которую он встроен.
