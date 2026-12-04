# Задание 01. Цифровой товар: наследованные поля сохраняются

- Тема: Наследование сущностей (Entity Inheritance)
- Difficulty: 1/10
- Что нужно сделать:
Добавить метод в `com.example.jpalab.service.ProductHierarchyService`:

Метод создаёт `DigitalProduct` с переданными `downloadUrl` и
`createdAt` (поле `createdAt` наследуется от `BaseEntity`),
сохраняет его и возвращает объект с назначенным `id`.
- Стартовый код:
```java
public DigitalProduct saveDigitalProduct(String downloadUrl, LocalDateTime createdAt) {
    // TODO
}
```
- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t17.TASK01Test#saveDigitalProductRoundTripsBaseFields
```

- Критерий приёмки:

- возвращаемый объект — `DigitalProduct` с непустым `id`;
- после `em.clear()` и `find(DigitalProduct.class, id)` в БД
  читаются переданные `downloadUrl` и `createdAt`.

- Подсказка (не решение):

`id` и `createdAt` объявлены в `BaseEntity` — у подкласса они
доступны как обычные поля. Стратегии наследования здесь ещё не
нужны: подкласс уже самостоятельная сущность.
