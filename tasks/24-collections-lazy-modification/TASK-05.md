# Задание 05. @EntityGraph: предикат и граф — одним запросом
- Тема: Collections
- Difficulty: 5/10
- Что нужно сделать:
Добавьте в `CategoryRepository` метод
`List<Category> findByNameContaining(String fragment)` с
аннотацией `@EntityGraph`, указывающей коллекцию `products`
(derived-метод: имя содержит фрагмент). Тест создаёт 4 категории
с префиксом (2, 1, 0 и 1 товаров) и ДЕКОЯ (3 товара), вызывает
метод и проверяет: ровно 1 prepared statement (предикат и граф
согласованы, N+1 нет); в результате 4 категории (декоя нет,
пустая категория на месте); доступ к коллекциям после транзакции
без исключений; суммарно 4 товара.
- Стартовый код:
```java
// CategoryRepository.java
public interface CategoryRepository extends JpaRepository<Category, Long> {

    // TODO: тема 24, задание 05
    // List<Category> findByNameContaining(String fragment)
    // + @EntityGraph: граф должен загрузить коллекцию products
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t24.TASK05Test#entityGraphLoadsCollectionWithoutNPlus1
```
- Критерий приёмки:
Тест проходит: 1 SQL, 4 категории (включая пустую), коллекции
инициализированы (доступ после транзакции безопасен), 4 товара.
- Подсказка (не решение):
Без `@EntityGraph` метод соберёт 1 + 4 = 5 запросов (тест упадёт
на первом же проверочном `isEqualTo(1)`). Граф на коллекции строит
LEFT JOIN, поэтому пустая категория не теряется — как и в
fetch join из задания 04.
