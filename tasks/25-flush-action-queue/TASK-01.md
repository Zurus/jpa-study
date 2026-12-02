# Задание 01. INSERT родителя раньше INSERT ребёнка
- Тема: Flush и ActionQueue
- Difficulty: 1/10
- Что нужно сделать:
Создайте сервис `com.example.jpalab.service.ActionQueueService`
(имя бина — `actionQueueService`) и метод
`Product createCategoryWithProduct(String categoryName, String productName)`.
В одной транзакции (`TransactionTemplate`) создайте `Category`
(`categoryName`) и `Product` (`productName`, price 100.00,
stockQuantity 5), связите их с обеих сторон
(`p.setCategory(c)` и `c.getProducts().add(p)`) и persist-ите оба
объекта. Возвращайте товар. Тест перехватывает SQL (SqlCapture)
вокруг вызова и проверяет, что INSERT категории выполнен РАНЬШЕ
INSERT товара (FK `products.category_id` ссылается на
`categories.id`), что INSERT-ов ровно по одному и что в БД FK
на месте.
- Стартовый код:
```java
// ActionQueueService.java
@Service("actionQueueService")
public class ActionQueueService {

    @PersistenceContext
    private EntityManager em;

    private final TransactionTemplate tx;

    public ActionQueueService(PlatformTransactionManager tm) {
        this.tx = new TransactionTemplate(tm);
    }

    // TODO: тема 25, задание 01
    // Product createCategoryWithProduct(String categoryName, String productName)
    // одна транзакция: Category + Product (price 100.00, stockQuantity 5),
    // связь с обеих сторон, persist родителя и ребёнка
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t25.TASK01Test#parentInsertBeforeChildInsert
```
- Критерий приёмки:
Тест проходит: в перехваченном SQL есть ровно по одному INSERT в
`categories` и `products`, и индекс INSERT категории меньше индекса
INSERT товара; в БД FK нового товара указывает на созданную
категорию.
- Подсказка (не решение):
Если сначала persist-ить ребёнка, INSERT товара пойдёт с FK,
которой ещё нет в таблице (на H2 это либо FK-ошибка, либо null —
зависит от реализации). Порядок persist-ов задаёт порядок
EntityInsertAction в ActionQueue, а IDENTITY-ключи делают INSERT
неотложным — но порядок «родитель раньше ребёнка» вы выбираете сами
порядком вызовов.
