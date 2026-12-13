# Кейс 40. Reserve stock без блокировки

- Тема: Пессимистичная блокировка: reserve stock (тема 40)
- Difficulty: 10/10
- Сценарий: два заказа одновременно резервируют последнюю единицу
  товара (остаток 1, каждый просит 1). Логика
  `ScenarioStockReservationService.reserveStock`: «прочитать
  остаток → решить → (медленный расчёт) → списать». Пока один
  резерв работает, второй обязан ПОДОЖДАТЬ и увидеть уже списанный
  остаток, после чего просто отклониться (false): успешных резервов
  ровно один, итоговый остаток 0, потоки не падают. Сейчас
  «проверка → решение → списание» выполняется без блокировки
  строки: оба потока читают остаток 1, оба списывают — второй
  «проваливается» версионным конфликтом (lost update).
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/service/ScenarioStockReservationService.java`
  и/или `src/main/java/com/example/jpalab/repository/
  ScenarioStockReservationRepository.java`) и исправь его, чтобы при
  одновременных резервах ровно один оказался успешным, без
  исключений и перерасхода. Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/example/jpalab/service/ScenarioStockReservationService.java`):

```java
@Transactional
public boolean reserveStock(String name, int quantity) {
    Product product = repository.findByName(name)
            .orElseThrow(() -> new IllegalStateException("нет товара: " + name));

    if (product.getStockQuantity() < quantity) {
        return false;
    }

    // «Медленный расчёт» скидок/накладных перед списанием.
    try {
        Thread.sleep(250);
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
    }

    product.setStockQuantity(product.getStockQuantity() - quantity);
    repository.save(product);
    return true;
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE40Test#concurrentReserveStopsAtZeroStock
```

- Критерий приёмки:
  - тест зелёный;
  - ни один из двух потоков не падает (лишний резерв вежливо
    отклоняется `false`, а не версионным конфликтом);
  - успешных резервов ровно один, итоговый остаток = 0
    (native-SELECT).
- Подсказка (не решение): между «прочитать остаток» и «списать»
  открыто окно, в которое вмешивается чужая транзакция — строку
  нужно читать так, чтобы это окно закрылось.
