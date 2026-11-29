# Задание 05. N+1 на @ManyToOne: обнаружение и лечение
- Тема: N+1
- Difficulty: 5/10
- Что нужно сделать:
Добавьте в `ProductRepository` метод
`List<Product> findAllWithCategoryLoaded()`: все товары вместе с
LAZY-категорией (`@ManyToOne`, прокси) ОДНИМ запросом. Тест
создаёт 4 товара: три с разными категориями и один БЕЗ категории.
Фаза A (тест сам) показывает наивный сценарий — 1 + 3 = 4 запроса.
Фаза B (ваш метод) проверяет: ровно 1 запрос, все 4 товара —
товар с null-категорией НЕ потерян, остальные категории
инициализированы и доступны без доп. SQL.
- Стартовый код:
```java
// ProductRepository.java
public interface ProductRepository extends JpaRepository<Product, Long>,
        JpaSpecificationExecutor<Product> {

    // TODO: тема 23, задание 05
    // List<Product> findAllWithCategoryLoaded()
    // один запрос: товары вместе с категорией (товары без категории
    // обязаны остаться в результате)
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t23.TASK05Test#manyToOneNPlus1DetectionAndFix
```
- Критерий приёмки:
Тест проходит: наивный сценарий — 4 запроса, ваш метод — ровно 1;
все 4 товара в результате (включая null-категорию), прокси
категорий инициализированы, повторный доступ — 0 SQL.
- Подсказка (не решение):
Варианты: `@Query` с fetch join по `p.category` или `@Query` +
`@EntityGraph(attributePaths = "category")` — в Hibernate 6.4 оба
строят LEFT JOIN, и null не теряется. Главный вопрос при выборе
join'а: что произойдёт со строкой товара, у которого категории нет?
