# Кейс 09. @Modifying без @Transactional

- Тема: @Modifying (тема 09)
- Difficulty: 9/10
- Сценарий: ночная перестановка остатков — весь «прилавок» партии
  товаров выставляется одним bulk-UPDATE
  (`ScenarioBulkRepository.setStockByPrefix`). Вызов через
  `ScenarioStockService.restockByPrefix` падает с исключением:
  bulk-UPDATE/DELETE на стороне JPA требует транзакционную границу, а у
  сервиса её нет (и теста-обёртки тоже быть не должно — это реальный
  вызов job'а).
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/service/ScenarioStockService.java`)
  и исправь его, чтобы массовая перестановка выполнялась: bulk-UPDATE
  прошёл, затронул всю партию, остаток записался в БД. Тест менять
  нельзя.
- Стартовый код (дефектное состояние, `src/main/java/com/example/jpalab/service/ScenarioStockService.java`):

```java
@Service("scenarioStockService")
public class ScenarioStockService {

    private final ScenarioBulkRepository scenarioBulkRepository;

    /** Выставляет остаток у всей партии товаров с указанным префиксом имени. */
    public int restockByPrefix(String prefix, int stock) {
        return scenarioBulkRepository.setStockByPrefix(prefix, stock);
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE09Test#bulkRestockAppliesToWholeBatch
```

- Критерий приёмки:
  - тест зелёный;
  - `restockByPrefix("T45-09-%", 7)` не бросает исключений и возвращает
    3 (число затронутых строк);
  - в БД (native-SELECT) у всех 3 товаров партии остаток = 7.
- Подсказка (не решение): `executeUpdate` bulk-запроса не выполняется
  «вхолостую» — дай методу транзакционную границу.
