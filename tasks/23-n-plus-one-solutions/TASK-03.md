# Задание 03. Лечение: @EntityGraph на derived-методе с предиктом
- Тема: N+1
- Difficulty: 3/10
- Что нужно сделать:
Добавьте в `CategoryRepository` derived-метод
`List<Category> findByNameStartingWith(String namePrefix)` и
настройте на него `@EntityGraph(attributePaths = "products")`.
Тест вызывает метод с префиксом, по которому подходит 3 категории
(2, 1 и 0 товаров), и проверяет: ровно 1 запрос, все 3 категории
включая пустую (граф строит LEFT JOIN), коллекции уже загружены.
- Стартовый код:
```java
// CategoryRepository.java
public interface CategoryRepository extends JpaRepository<Category, Long> {

    // TODO: тема 23, задание 03
    // @EntityGraph(attributePaths = "products")
    // List<Category> findByNameStartingWith(String namePrefix);
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t23.TASK03Test#entityGraphEliminatesNPlus1OnOneToMany
```
- Критерий приёмки:
Тест проходит: наивная фаза (тест сам) — 5 запросов, ваш метод —
ровно 1; предикт по префиксу имени работает, пустая категория из
выборки осталась в результате, коллекции инициализированы и
доступны без доп. SQL.
- Подсказка (не решение):
`@EntityGraph` — декларация «что загрузить» без JPQL: граф
накладывается на любой запрос метода, derived или @Query. Проверьте
в логе SQL: join'у коллекции здесь тот же левый, что и у ручного
fetch join.
