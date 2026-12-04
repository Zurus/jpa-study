# Задание 10. Сумма по пути вложенного типа

- Тема: Embedded-типы и конвертеры
- Difficulty: 10/10
- Что нужно сделать:
Добавить метод в `com.example.jpalab.service.OfferService`:

Метод возвращает сумму `basePrice.amount` по всем `Offer`,
у которых `basePrice.currency` равна переданной валюте
(JPQL по пути через вложенный тип). Если подходящих `Offer`
нет, метод возвращает `null` (SQL SUM по пустому множеству).
- Стартовый код:
```java
public BigDecimal sumBaseAmountByCurrency(String currency) {
    // TODO
}
```
- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t18.TASK10Test#sumBaseAmountByCurrencyNullWhenEmpty
```

- Критерий приёмки:

- два `Offer` с валютой EUR (10.00 и 25.50) и один с USD
  (100.00): `sumBaseAmountByCurrency("EUR")` = 35.50,
  `sumBaseAmountByCurrency("USD")` = 100.00;
- `sumBaseAmountByCurrency("GBP")` = `null` (не 0 и не
  исключение).

- Подсказка (не решение):

Путь к полю вложенного типа в JPQL пишется через точку; SQL SUM
по пустому множеству отдаёт NULL, а Hibernate — как `null`.
