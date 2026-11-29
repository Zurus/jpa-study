# Задание 07. N+1 на @ElementCollection: обнаружение и лечение
- Тема: N+1
- Difficulty: 7/10
- Что нужно сделать:
Добавьте в `ProductRepository` метод
`List<Product> findAllWithTagsLoaded()`: все товары вместе с
LAZY-элементной коллекцией `tags` (Set&lt;String&gt;,
@ElementCollection) ОДНИМ запросом. Тест создаёт 3 товара
(2 строковых тега, 1 тег, 0 тегов). Фаза A (тест сам) — наивный
цикл: 1 + 3 = 4. Фаза B (ваш метод): ровно 1 запрос, 3 товара,
множества строк инициализированы с правильным содержимым.
- Стартовый код:
```java
// ProductRepository.java
public interface ProductRepository extends JpaRepository<Product, Long>,
        JpaSpecificationExecutor<Product> {

    // TODO: тема 23, задание 07
    // List<Product> findAllWithTagsLoaded()
    // один запрос: товары вместе с element collection tags
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t23.TASK07Test#elementCollectionNPlus1DetectionAndFix
```
- Критерий приёмки:
Тест проходит: наивный сценарий — 4 запроса, ваш метод — ровно 1;
3 товара, коллекции строк загружены (R1 — два тега, R2 — один,
R3 — пусто), повторный доступ — 0 SQL.
- Подсказка (не решение):
@ElementCollection для Hibernate — такая же LAZY-коллекция в
отдельной таблице (product_tags), что и ассоциативная: N+1 и
лечение fetch join'ом полностью аналогичны предыдущим заданиям.
Разница — в том, что «коллекция» хранит не сущности, а скаляры.
