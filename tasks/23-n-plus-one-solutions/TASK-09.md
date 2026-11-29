# Задание 09. DTO-проекция: убрать N+1, не загружая коллекции
- Тема: N+1
- Difficulty: 9/10
- Что нужно сделать:
Два артефакта:
1) Open interface projection `com.example.jpalab.dto.CategoryProductPair`
с геттерами `String getCategoryName()` и `String getProductName()`.
2) Метод `List<CategoryProductPair> findAllCategoryProductPairs()`
в `CategoryRepository`: плоский запрос «строка на пару
категория-товар» с join'ом коллекции (каждый товар — отдельная
строка; у пустой категории — строка с null-товаром).
Тест создаёт 3 категории (2, 1 и 0 товаров). Фаза A (тест сам) —
наивный сценарий: 1 + 3 = 4. Фаза B (ваши артефакты): ровно 1
запрос и 4 строки — 2 + 1 + 1 (null-товар). При этом LAZY-
коллекции сущностей НЕ загружаются вообще: проекция читает
значения прямо из join'а.
- Стартовый код:
```java
// CategoryProductPair.java (новый файл, пакет com.example.jpalab.dto)
// TODO: тема 23, задание 09
public interface CategoryProductPair {
    String getCategoryName();
    String getProductName();
}

// CategoryRepository.java
public interface CategoryRepository extends JpaRepository<Category, Long> {

    // TODO: тема 23, задание 09
    // List<CategoryProductPair> findAllCategoryProductPairs()
    // одна строка на пару "категория-товар", пустая категория
    // даёт строку с null-товаром
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t23.TASK09Test#dtoProjectionRemovesNPlus1
```
- Критерий приёмки:
Тест проходит: наивный сценарий — 4 запроса, ваша проекция —
ровно 1; 4 строки: две пары категории A, одна пара категории B и
строка «C + null».
- Подсказка (не решение):
Если вам нужны только строки данных, а не сущности, — не
загружайте сущности: select-часть с псевдонимами
(`c.name as categoryName, p.name as productName`) и join без
`fetch` достаточны. Сравнивайте стоимость: join-проверка N+1
(запросы) и плоская проекция (строк).
