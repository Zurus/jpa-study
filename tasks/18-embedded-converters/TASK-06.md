# Задание 06. Авто-конвертер: @Converter(autoApply = true)

- Тема: Embedded-типы и конвертеры
- Difficulty: 6/10
- Что нужно сделать:
Создать конвертер
`DiscountTypeConverter implements AttributeConverter<DiscountType, String>`
(любой пакет в `src/main`): `PERCENT` → `"P"`, `FIXED` → `"F"`,
обратно по тем же кодам.

Пометить класс `@Converter(autoApply = true)`. Поле
`discountType` в `Offer` аннотировать НЕ нужно: авто-конвертер
применяется ко всем постоянным полям этого типа.
- Стартовый код:
```java
// TODO: создать класс DiscountTypeConverter (AttributeConverter<DiscountType, String>)
// с @Converter(autoApply = true) (см. «Что нужно сделать»)
```
- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t18.TASK06Test#autoAppliedConverterNeedsNoAnnotation
```

- Критерий приёмки:

- для сохранённых `Offer` с `discountType = PERCENT` и `FIXED`
  в колонке `offer.discount_type` лежат `"P"` и `"F"`;
- на поле `discountType` нет ни `@Convert`, ни `@Enumerated`.

- Подсказка (не решение):

Область действия `autoApply` — весь persistence unit:
проверьте, что это не влияет на другие enum-типы (например,
`ProductStatus`).
