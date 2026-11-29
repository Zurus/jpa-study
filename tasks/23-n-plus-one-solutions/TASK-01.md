# Задание 01. Обнаружение N+1 на @OneToMany: замер
- Тема: N+1
- Difficulty: 1/10
- Что нужно сделать:
Добавьте в `ProductService` метод
`Map<String, List<String>> categoryProductsReport()`: отчёт
«имя категории -> отсортированные имена её товаров». Реализуйте
НАИВНО — это задание об обнаружении, а не лечении: сначала список
всех категорий, затем в цикле обращение к LAZY-коллекции
`category.getProducts()`. Пустая категория даёт пустой список, но
SELECT-а всё равно стоит. При необходимости добавьте в сервис
зависимость от `CategoryRepository`.
Тест создаёт 4 категории (2, 1, 1 и 0 товаров), вызывает метод и
проверяет: содержимое карты (все 4 категории) и ровно 5 prepared
statements (1 + 4).
- Стартовый код:
```java
// ProductService.java
@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    // TODO: при необходимости добавьте CategoryRepository

    // TODO: тема 23, задание 01
    // Map<String, List<String>> categoryProductsReport()
    // наивно: список категорий + цикл по getProducts()
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t23.TASK01Test#measureOneToManyNPlus1OnCategories
```
- Критерий приёмки:
Тест проходит: в карте все 4 категории (у пустой — пустой список),
в окне замера ровно 5 prepared statements — это и есть N+1:
один запрос по сущностям и по одному на каждую LAZY-коллекцию.
- Подсказка (не решение):
Считаете не «запросы в логе», а `getPrepareStatementCount()` после
`Statistics.clear()` — так замер не зависит от кэша prepared
statements. Пустая коллекция тоже стоит SELECT: Hibernate не знает,
что она пуста, не стреляв запросом.
