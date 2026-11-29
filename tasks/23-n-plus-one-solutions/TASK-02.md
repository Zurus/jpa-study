# Задание 02. Лечение: left join fetch на @OneToMany
- Тема: N+1
- Difficulty: 2/10
- Что нужно сделать:
Добавьте в `CategoryRepository` метод
`List<Category> findAllWithProductsJoined()`: все категории ВМЕСТЕ
с коллекциями `products` ОДНИМ запросом. Используйте JPQL-запрос с
fetch join по коллекции. Тест проверяет: 4 категории (2, 1, 1 и 0
товаров) — включая пустую, 1 prepared statement, без дубликатов
инстанции и без дополнительных запросов при доступе к коллекциям.
- Стартовый код:
```java
// CategoryRepository.java
public interface CategoryRepository extends JpaRepository<Category, Long> {

    // TODO: тема 23, задание 02
    // List<Category> findAllWithProductsJoined()
    // один запрос на категории вместе с коллекциями products
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t23.TASK02Test#joinFetchEliminatesNPlus1OnOneToMany
```
- Критерий приёмки:
Тест проходит: наивная фаза (сделана самим тестом) — 5 запросов,
ваш метод — ровно 1; все 4 категории в результате (пустая не
потеряна), коллекции инициализированы, повторный доступ к ним —
0 SQL.
- Подсказка (не решение):
`fetch` в join'е говорит Hibernate: «загрузи коллекцию тем же
запросом». Какой именно join (левой или внутренний) не потеряет
категорию без товаров — вспомните, что делает INNER join со
строкой, у которой правой части нет.
