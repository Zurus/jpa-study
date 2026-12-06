# Задание 07. Фрагмент-«клей»: композиция собственных derived-методов

- Тема: Custom repository implementations
- Difficulty: 7/10
- Что нужно сделать:
  1. Добавьте в `ProductRepository` (стартовый интерфейс, существующие
     методы не трогать) ДВА derived-метода:

     ```java
     List<Product> findByCategoryName(String name);

     List<Product> findByNameIn(List<String> names);
     ```

  2. Добавьте в `ProductRepositoryCustom` сигнатуру:
     `List<Product> productsInCategoryWithNames(String categoryName, List<String> names);`
  3. Реализуйте в `ProductRepositoryImpl` БЕЗ собственного JPQL:
     - получите доступ к прокси репозитория самоинъекцией
       (`@Autowired @Lazy ProductRepository self` — цикл
       «репозиторий → фрагмент → репозиторий» разбивает ленивая
       прокси);
     - вызовите `self.findByCategoryName(categoryName)` и
       `self.findByNameIn(names)`;
     - в Java возьмите пересечение двух выборок (товар и в категории,
       и с именем из списка) и отсортируйте результат по имени asc.
     Пустое пересечение ⇒ пустой список.
  Почему это интересно: фрагмент не пишет ни строчки HQL — он
  склеивает ДВЕ декларативные формы (derived-запросы) и добавляет
  бизнес-логику (пересечение) между ними.
  Тест проверяет: для T34-A и имен [T34-A1, T34-A3, T34-B1]
  результат [T34-A1, T34-A3] (B1 — чужая категория, A2 — не в списке);
  в SQL-логе ровно ДВА `select` (по одному на каждый derived-вызов).
- Стартовый код (добавить в `ProductRepositoryImpl`):

```java
    @Autowired
    @Lazy
    private ProductRepository self;

    /**
     * Тема 34, задание 07: пересечение выборок
     * findByCategoryName и findByNameIn — в Java, без собственного
     * JPQL; сортировка по имени asc.
     */
    public List<Product> productsInCategoryWithNames(String categoryName,
                                                     List<String> names) {
        // TODO: тема 34, задание 07
        throw new UnsupportedOperationException("TASK-07");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t34.TASK07Test#composesOwnDerivedQueries
```

- Критерий приёмки:
  - тест зелёный;
  - пересечение [T34-A1, T34-A3] в порядке по имени;
  - ровно два `select` — каждый derived-метод один запрос,
    собственного HQL в реализации нет.
- Подсказка (не решение):
  пересечение проще собирать через `Set<Long>` id одного из списков
  и фильтр второго; `@Lazy` обязателен — без него Spring не сможет
  разрешить циклическую зависимость на старте.
