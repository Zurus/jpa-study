# Задание 01. Провода: конвенция `<Base>Custom` + `<Base>Impl`

- Тема: Custom repository implementations
- Difficulty: 1/10
- Что нужно сделать:
  1. Создайте `com.example.jpalab.repository.ProductRepositoryCustom`
     (интерфейс) и добавьте в него одну сигнатуру:
     `long productsInCategory(String categoryName);`
  2. Создайте `com.example.jpalab.repository.ProductRepositoryImpl`
     (`@Repository`, поле `@PersistenceContext EntityManager em`)
     и реализуйте `productsInCategory`: ОДИН JPQL count-запрос
     через `em.createQuery` (число товаров категории).
  3. Добавьте `ProductRepositoryCustom` в `extends`
     `ProductRepository` (одна строка, существующие методы не трогать).
  Тест вызывает метод ЧЕРЕЗ прокси `ProductRepository`: если
  фрагмент не подключён (нет Custom/Impl/extends), у прокси такого
  метода нет и тест красный. Проверяется: результат == 3 (для
  категории T34-A) и ровно ОДИН `select` в SQL-логе (count-запрос
  с join по категории, а не обход товаров по одному).
- Стартовый код (добавить в `ProductRepositoryImpl`):

```java
    /**
     * Тема 34, задание 01: количество товаров категории.
     * Один JPQL count-запрос через EntityManager.
     */
    public long productsInCategory(String categoryName) {
        // TODO: тема 34, задание 01
        throw new UnsupportedOperationException("TASK-01");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t34.TASK01Test#fragmentIsWired
```

- Критерий приёмки:
  - тест зелёный;
  - для категории T34-A результат 3;
  - в SQL-логе ровно один `select` и ни одного DML.
- Подсказка (не решение):
  это «вход» в тему: убедитесь, что вы поняли, КАК Spring Data
  находит `ProductRepositoryImpl` и подключает его в прокси
  (имя файла и тип интерфейса — не случайны).
