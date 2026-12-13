# Кейс 19. @Transactional без rollbackFor

- Тема: Управление транзакциями: rollback (тема 19)
- Difficulty: 9/10
- Сценарий: пакетная синхронизация цен
  `ScenarioPriceSyncService.syncPrices`. Бизнес-контракт: партия
  атомарна — если хотя бы одно изменение в партии не проходит
  валидацию (отрицательная цена), изменения НЕ применяются вообще:
  транзакция откатывается целиком. Сейчас партия «половинчато
  коммитится»: изменение, которое успело примениться до ошибки,
  остаётся в БД, а приложение получает `ScenarioSyncException`.
- Что нужно сделать: найди баг в
  `src/main/java/com/example/jpalab/service/ScenarioPriceSyncService.java`
  и исправь его, чтобы невалидная партия откатывалась целиком. Тест
  менять нельзя.
- Стартовый код (дефектное состояние, фрагмент):

```java
@Transactional
public void syncPrices(Map<Long, BigDecimal> priceById) throws ScenarioSyncException {
    for (Map.Entry<Long, BigDecimal> entry : priceById.entrySet()) {
        Product product = productRepository.findById(entry.getKey()).orElseThrow();
        if (entry.getValue().signum() < 0) {
            throw new ScenarioSyncException(
                    "отрицательная цена для товара " + product.getId());
        }
        product.setPrice(entry.getValue());
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE19Test#invalidBatchRollsWholeSync
```

- Критерий приёмки:
  - тест зелёный;
  - невалидная партия бросает `ScenarioSyncException`;
  - после отката цена товара, для которого в партии было
    допустимое изменение, НЕ изменилась (native-SELECT, мимо L1-кэша).
- Подсказка (не решение): `ScenarioSyncException` — checked
  exception. Вспомни, какие исключения по умолчанию откатывают
  транзакцию в Spring, и как расширить этот список на свой
  тип.
