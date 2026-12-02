# Задание 10. Ловушка: изменение коллекции detached Category не сохраняется
- Тема: Collections
- Difficulty: 10/10
- Что нужно сделать:
Добавьте в `CollectionBehaviorService` метод
`DetachedModificationReport modifyDetachedCollection(Long categoryId,
String addedProductName)`: (1) во внутренней транзакции загрузите
`Category` и инициализируйте его коллекцию (обратитесь к `size()`);
(2) в НОВОЙ транзакции добавьте в коллекцию оторванной сущности
новый transient `Product` с заданным именем (без persist, без
merge), засеките prepared statements и размер коллекции в памяти;
(3) нейтивным запросом (мимо L1-кэша) посчитайте товары категории
в БД. Создайте record
`com.example.jpalab.dto.DetachedModificationReport(int sqlInModificationTx,
int inMemorySize, int dbCountAfterCommit)` и верните отчёт.
Тест создаёт категорию с 2 товарами и проверяет: в транзакции
модификации не было ни одного SQL (0); в памяти элемент появился
(3); в БД изменений нет (2) — модификация оторванной коллекции
теряется молча.
- Стартовый код:
```java
// CollectionBehaviorService.java
    // TODO: тема 24, задание 10
    // DetachedModificationReport modifyDetachedCollection(Long categoryId,
    //                                                     String addedProductName)
    // tx1: em.find + инициализация коллекции;
    // tx2: add в коллекцию DETACHED-сущности -> замер SQL и размера;
    // tx3: нейтивный count(*) -> итог
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t24.TASK10Test#detachedCollectionModificationTrap
```
- Критерий приёмки:
Тест проходит: в отчёте (0, 3, 2) — ни одного SQL при добавлении
в коллекцию оторванной сущности, в памяти 3 элемента, в БД
по-прежнему 2.
- Подсказка (не решение):
Не «печатайте» изменение: ни `em.persist`, ни `em.merge`, ни
`flush` между шагами — задача ровно в том, чтобы показать, что
Hibernate за оторванной коллекцией не следит. Если в BД вдруг
стало 3 — что-то в цепочке всё-таки сохранило элемент
(часто — забытый merge или persist).
