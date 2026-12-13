# Кейс 34. Custom repository без EntityManager

- Тема: Custom repository implementations (тема 34)
- Difficulty: 4/10
- Сценарий: репорт «стоимость остатка по партии товаров»
  (sum(price × stockQuantity)) реализован в кастомном фрагменте
  репозитория (конвенция `<Base>Custom` + `<Base>Impl`).
  Класс-реализация создан Spring Data по конвенции, но
  `EntityManager` в него не подставляется: поле объявлено без
  аннотации и остаётся null — вызов метода падает NPE.
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/repository/
  ScenarioStockValueRepositoryCustomImpl.java`) и исправь его, чтобы
  метод возвращал сумму стоимости остатка партии. Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/example/jpalab/repository/
  ScenarioStockValueRepositoryCustomImpl.java`):

```java
public class ScenarioStockValueRepositoryCustomImpl implements ScenarioStockValueRepositoryCustom {

    // «Голое» поле — никто не знает, что сюда нужно что-то подставить.
    private jakarta.persistence.EntityManager em;

    @Override
    public BigDecimal totalStockValue(String namePrefix, int minStock) {
        return em.createQuery(
                        "select sum(p.price * p.stockQuantity) from Product p "
                                + "where p.name like :prefix and p.stockQuantity >= :min",
                        BigDecimal.class)
                .setParameter("prefix", namePrefix + "%")
                .setParameter("min", minStock)
                .getSingleResult();
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE34Test#totalStockValueIsComputedByCustomRepository
```

- Критерий приёмки:
  - тест зелёный;
  - `totalStockValue("T45-34-", 2)` = 90.00 (10.00 × 5 + 20.00 × 2);
  - NPE нет: `EntityManager` в класс-реализацию подставлен.
- Подсказка (не решение): Spring Data сам создаёт экземпляр
  кастомной реализации и сам подставляет в него зависимости — но
  только те, что объявлены подходящими аннотациями.
