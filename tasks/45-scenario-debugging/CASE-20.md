# Кейс 20. @Lock вне транзакции

- Тема: Пессимистичные блокировки: @Lock (тема 20)
- Difficulty: 10/10
- Сценарий: два заказа одновременно резервируют один товар
  (остаток 10, каждый просит 8). Логика
  `ScenarioReserveService.reserveStock`: «прочитать остаток под
  блокировкой строки (SELECT ... FOR UPDATE), подождать расчёт
  (~150 мс), списать». Пока один резерв работает, второй обязан
  ПОДОЖДАТЬ блокировку и увидеть уже списанный остаток — тогда
  резерв успеет только один, и итоговый остаток будет 2. Сейчас
  блокировка не работает: оба потока читают остаток 10, оба
  списывают, и «успешных» резервов выходит два.
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/service/ScenarioReserveService.java`
  и/или `src/main/java/com/example/jpalab/repository/ScenarioReserveRepository.java`)
  и исправь его, чтобы блокировка строки реально действовала и
  потоки шли по одному. Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/example/jpalab/service/ScenarioReserveService.java`):

```java
public boolean reserveStock(String name, int quantity) {
    Product product = scenarioReserveRepository.findByNameLocked(name)
            .orElseThrow(() -> new IllegalStateException("нет товара: " + name));

    if (product.getStockQuantity() < quantity) {
        return false;
    }

    try {
        Thread.sleep(150); // «медленный расчёт» перед списанием
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
    }

    product.setStockQuantity(product.getStockQuantity() - quantity);
    scenarioReserveRepository.save(product);
    return true;
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE20Test#concurrentReserveDoesNotLoseUpdates
```

- Критерий приёмки:
  - тест зелёный;
  - оба потока завершились без ошибок;
  - «успешных» резервов ровно один (второй дождётся блокировки и
    увидит списанный остаток);
  - итоговый остаток = 2.
- Подсказка (не решение): `SELECT ... FOR UPDATE` держит блокировку
  строки до конца ТРАНЗАКЦИИ. Проверь, в какой транзакционной
  границе выполняется вся логика «прочитать — подождать —
  списать»: не только чтение, но и запись.
