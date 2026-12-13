# Кейс 32. @Transactional: self-invocation

- Тема: @Transactional: self-invocation (тема 32)
- Difficulty: 2/10
- Сценарий: выровнять остаток по списку позиций склада. Контракт:
  каждая позиция обновляется в СВОЕЙ транзакционной границе —
  `applyStockInOwnTransaction` помечен `@Transactional`, но вызывается
  напрямую из метода того же класса (без прокси), поэтому граница не
  открывается, и `em.flush` выполняется вне транзакции
  (`TransactionRequiredException`).
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/service/ScenarioStockAdjustService.java`)
  и исправь его, чтобы каждая позиция обновлялась в своей свежей
  транзакционной границе. Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/example/jpalab/service/ScenarioStockAdjustService.java`):

```java
public void adjustStocks(List<Long> ids, int target) {
    for (Long id : ids) {
        // «Своя транзакция на позицию» — но вызов идёт напрямую,
        // внутри того же класса.
        applyStockInOwnTransaction(id, target);
    }
}

@Transactional
public void applyStockInOwnTransaction(Long id, int target) {
    ...
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE32Test#eachItemIsAdjustedInFreshTransaction
```

- Критерий приёмки:
  - тест зелёный;
  - остаток каждой из трёх позиций стал 55 (native-SELECT);
  - `TransactionRequiredException` нет: транзакционная граница на
    позицию открывается.
- Подсказка (не решение): `@Transactional` работает, только если
  метод вызывается через прокси Spring, — посмотри, кто именно делает
  вызов.
