# Кейс 28. Dirty checking после открепления

- Тема: Dirty checking и snapshot (тема 28)
- Difficulty: 8/10
- Сценарий: `ScenarioProductUpdateService.updateStock` обновляет
  остаток товара. Автор кода полагался на dirty checking: загрузил
  сущность, изменил поле и ждал, что Hibernate сам зафиксирует
  изменение при commit. Но `findById` выполняется в своей транзакции
  и возвращает ОТКРЕПЛЁННУЮ (detached) сущность, а метод не обёрнут в
  транзакцию — в текущем контексте персистентности сущность не
  управляется. Изменение detached-объекта Hibernate не видит: оно
  молча теряется, и в БД остаётся старое значение.
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/service/ScenarioProductUpdateService.java`)
  и исправь его, чтобы обновление остатка реально сохранялось.
  Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/example/jpalab/service/ScenarioProductUpdateService.java`):

```java
public void updateStock(Long id, int newStock) {
    Product product = productRepository.findById(id).orElseThrow(); // своя tx -> detached
    product.setStockQuantity(newStock);
    // Ожидание: dirty checking сам зафиксирует изменение. Но сущность detached —
    // изменение не сохраняется.
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE28Test#stockUpdateIsPersisted
```

- Критерий приёмки:
  - тест зелёный;
  - в БД остаток равен 42 (изменение сохранено, а не потеряно).
- Подсказка (не решение): dirty checking работает только для
  УПРАВЛЯЕМЫХ сущностей в открытом контексте персистентности —
  проверь, в каком состоянии сущность в момент изменения и commit.
