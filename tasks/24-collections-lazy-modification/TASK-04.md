# Задание 04. JOIN FETCH: коллекции загружаются одним запросом
- Тема: Collections
- Difficulty: 4/10
- Что нужно сделать:
Добавьте в `CollectionBehaviorService` метод
`List<Category> categoriesWithProductsFetched(String namePrefix)`:
в одной транзакции одним JPQL-запросом (fetch join по коллекции
`products`) загрузите категории, чьё имя начинается с `namePrefix`,
вместе с коллекциями, и верните список. Тест создаёт 4 категории
с префиксом (2, 1, 1 и 0 товаров) и ДЕКОЯ с другим именем (3
товара), и проверяет: ровно 1 prepared statement; в результате
4 категории (декоя нет, пустая категория НА МЕСТЕ с пустой
инициализированной коллекцией); доступ к коллекции каждой категории
ВНЕ транзакции (тест обращается уже после возврата метода) не
бросает исключений; суммарно 4 товара.
- Стартовый код:
```java
// CollectionBehaviorService.java
    // TODO: тема 24, задание 04
    // List<Category> categoriesWithProductsFetched(String namePrefix)
    // один запрос: left join fetch по коллекции products,
    // предикат c.name like :p (p = namePrefix + "%")
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t24.TASK04Test#fetchJoinLoadsCollectionInOneQuery
```
- Критерий приёмки:
Тест проходит: 1 SQL, 4 категории (включая пустую), доступ ко всем
коллекциям после окончания транзакции без исключений, 4 товара.
- Подсказка (не решение):
`left` в `left join fetch` не декорация: без него пустая категория
выйдет из результата, и тест упадёт по размеру списка. После
fetch join коллекция УЖЕ инициализирована — именно поэтому её
можно трогать у detached-сущности.
