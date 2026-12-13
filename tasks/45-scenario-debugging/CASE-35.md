# Кейс 35. Keyset pagination без tie-breaker

- Тема: Keyset pagination (тема 35)
- Difficulty: 5/10
- Сценарий: экспорт каталога страницами «дальше по курсору»
  (keyset pagination) в порядке роста цены. Курсор хранит только
  последнюю цену. Контракт: каждый товар попадает в экспорт ровно
  ОДИН раз, сколько бы товаров ни делили одну и ту же цену. Сейчас
  товары с ценой, равной цене последней строки предыдущей страницы,
  пропускаются (`price > :last`) и теряются.
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/service/ScenarioKeysetCatalogService.java`)
  и исправь его, чтобы экспорт покрывал все товары партии ровно по
  одному разу в порядке роста цены. Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/example/jpalab/service/ScenarioKeysetCatalogService.java`):

```java
} else {
    // Курсор хранит только цену.
    page = em.createQuery(
                    "select p from Product p "
                            + "where p.name like :prefix and p.price > :last "
                            + "order by p.price asc",
                    Product.class)
            .setParameter("prefix", namePrefix + "%")
            .setParameter("last", lastPrice)
            .setMaxResults(pageSize)
            .getResultList();
}
...
lastPrice = page.get(page.size() - 1).getPrice();
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE35Test#exportCoversEveryProductExactlyOnce
```

- Критерий приёмки:
  - тест зелёный;
  - экспорт содержит все 5 товаров партии, каждый ровно один раз
    (никаких пропусков и дублей);
  - порядок — по возрастанию цены.
- Подсказка (не решение): ключ сортировки не уникален — курсору нужен
  второй, уникальный, компонент позиции.
