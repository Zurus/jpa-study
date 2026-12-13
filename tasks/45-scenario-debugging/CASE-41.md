# Кейс 41. Идемпотентная операция с повторным вызовом

- Тема: Идемпотентные операции (тема 41)
- Difficulty: 1/10
- Сценарий: интеграционный фид товаров присылает товары по
  `externalSku` — UNIQUE-колонке-идентификатору. Контракт
  `ScenarioIdempotentCatalogService.upsertByExternalSku`:
  повторный вызов с тем же `externalSku` обязан вернуть УЖЕ
  существующий товар — без дубликата и без падения. Сейчас
  каждый вызов создаёт новую строку: повторная доставка из фида
  либо роняет операцию нарушением UNIQUE, либо оставляет дубль.
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/service/ScenarioIdempotentCatalogService.java`)
  и исправь его, чтобы повторный вызов с тем же `externalSku`
  возвращал тот же товар. Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/example/jpalab/service/ScenarioIdempotentCatalogService.java`):

```java
@Transactional
public Long upsertByExternalSku(String externalSku, String name, BigDecimal price) {
    // Баг: операция не идемпотентна — каждый вызов создаёт новую строку.
    Product product = Product.builder()
            .name(name)
            .price(price)
            .externalSku(externalSku)
            .stockQuantity(0)
            .build();
    return repository.save(product).getId();
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE41Test#sameExternalSkuReturnsSameProduct
```

- Критерий приёмки:
  - тест зелёный;
  - повторный вызов с тем же `externalSku` возвращает тот же id;
  - в таблице `products` ровно одна строка с этим `externalSku`
    (native-SELECT).
- Подсказка (не решение): операция должна сначала СПРОСИТЬ
  базу, существует ли уже значение по ключу, и только потом
  решить, создавать ли новое.
