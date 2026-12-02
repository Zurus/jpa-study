# Задание 07. Добавление Product в LAZY-коллекцию
- Тема: Collections
- Difficulty: 7/10
- Что нужно сделать:
Добавьте в `CollectionBehaviorService` метод
`Product addProductToCategory(Long categoryId, String productName)`:
в одной транзакции загрузите `Category` по id, создайте новый
`Product` (указанное имя, price 100.00, stockQuantity 5,
двунаправленная связь: и `p.setCategory(c)`, и добавление в
`c.getProducts()`), сохраните его (через каскад) и верните
сущность. Тест создаёт категорию с 2 товарами, замеряет prepared
statements вокруг вызова и нейтивно (мимо L1-кэша) проверяет
итог в БД: ровно 2 SQL — в этом стеке Hibernate 6.4 при ЧИСТОМ
добавлении в НЕинициализированную LAZY-коллекцию коллекцию НЕ
грузит (SELECT категории + INSERT товара); у категории стало
3 товара; FK нового товара указывает на категорию.
- Стартовый код:
```java
// CollectionBehaviorService.java
    // TODO: тема 24, задание 07
    // Product addProductToCategory(Long categoryId, String productName)
    // в одной транзакции: em.find, новый Product (100.00, 5),
    // c.getProducts().add(p) (каскад PERSIST на flush), вернуть p
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t24.TASK07Test#addProductToLazyCollection
```
- Критерий приёмки:
Тест проходит: метод вернул сохранённый Product (id присвоен),
вокруг вызова ровно 2 prepared statements, нейтивный count — 3,
нейтивный FK — id категории.
- Подсказка (не решение):
Если вы «для контроля» посмотрите `size()` коллекции до add —
получите 3 SQL и красный тест: добавление в bag не требует
сведения о текущих элементах, и Hibernate 6.4 этим пользуется.
Связку ставьте с обеих сторон: FK живёт на стороне `products`,
но `category` у товара должен быть тем же объектом.
