# Кейс 05. Dirty checking без save()

- Тема: Dirty checking и snapshot (тема 28)
- Difficulty: 5/10
- Сценарий: складской менеджер меняет цену существующего товара. В
  `ScenarioPricingService.updatePrice` явного `save()` нет — изменение
  загруженного товара должно применить JPA к концу работы (dirty
  checking). Фактически цена в БД не меняется: изменение «теряется»
  молча, без исключений.
- Что нужно сделать: найди баг в
  `src/main/java/com/example/jpalab/service/ScenarioPricingService.java`
  и исправь его, чтобы изменение цены попало в БД без явного `save()`.
  Тест менять нельзя.
- Стартовый код (дефектное состояние, `src/main/java/com/example/jpalab/service/ScenarioPricingService.java`):

```java
@Service("scenarioPricingService")
public class ScenarioPricingService {

    private final ProductRepository productRepository;

    public void updatePrice(long id, BigDecimal newPrice) {
        Product product = productRepository.findById(id).orElseThrow();
        product.setPrice(newPrice);
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE05Test#priceChangeIsAppliedWithoutExplicitSave
```

- Критерий приёмки:
  - тест зелёный;
  - после `updatePrice(id, 150.00)` цена товара в БД (native-SELECT,
    мимо L1-кэша) равна 150.00;
  - явного `save()` в методе быть не нужно — изменение применяет
    dirty checking.
- Подсказка (не решение): dirty checking работает только для УПРАВЛЯЕМОЙ
  сущности — проверь, управляемым ли товар остаётся в момент правки и
  есть ли у работы транзакционная граница.
