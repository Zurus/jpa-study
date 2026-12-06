# Задание 05. Нативный запрос внутри реализации

- Тема: Custom repository implementations
- Difficulty: 5/10
- Что нужно сделать:
  1. Добавьте в `ProductRepositoryCustom` сигнатуру:
     `List<String> productNamesOrderedBySqlValue(String categoryName);`
  2. Реализуйте в `ProductRepositoryImpl` через
     `em.createNativeQuery` (тип результата `String.class`):
     нативный SQL, который
     - JOIN-ит таблицы `products` и `categories` по `category_id`;
     - фильтрует по имени категории (именованный параметр `:name`);
     - сортирует по `price * stock_quantity` desc (ИМЕНА КОЛОНОК,
       а не атрибуты сущности), тай-брейк `name` asc.
  Почему фрагмент: тема 03 знала `nativeQuery = true` в `@Query`
  на интерфейсе; здесь SQL-строка рождается и исполняется в коде
  реализации — и в ней работают имена колонок БД.
  Тест проверяет: для T34-A результат [T34-A3, T34-A2, T34-A1]
  (стоимости 50, 20, 10); в SQL-логе ровно один `select`,
  и в нём `join categories` (JOIN таблиц).
- Стартовый код (добавить в `ProductRepositoryImpl`):

```java
    /**
     * Тема 34, задание 05: имена товаров категории, отсортированные
     * по price * stock_quantity desc, тай-брейк name asc.
     * em.createNativeQuery — SQL с именами колонок.
     */
    public List<String> productNamesOrderedBySqlValue(String categoryName) {
        // TODO: тема 34, задание 05
        throw new UnsupportedOperationException("TASK-05");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t34.TASK05Test#nativeQueryInsideImplementation
```

- Критерий приёмки:
  - тест зелёный;
  - T34-A ⇒ [T34-A3, T34-A2, T34-A1];
  - один `select` с `join categories`.
- Подсказка (не решение):
  в нативном SQL `stock_quantity` — колонка, а не `stockQuantity`;
  именованные параметры (`:name`) работают и в нативном запросе
  (Hibernate подставит плейсхолдеры).
