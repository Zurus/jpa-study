# Задание 09. Cascade persist: один persist родителя
- Тема: Flush и ActionQueue
- Difficulty: 9/10
- Что нужно сделать:
Добавьте в `ActionQueueService` метод
`Long saveCategoryWithNewProduct(String categoryName, String productName)`.
В одной транзакции соберите в ПАМЯТИ граф: `Category`
(`categoryName`) + `Product` (`productName`, price 200.00,
stockQuantity 10) со связью с обеих сторон, затем сделайте ОДИН
`em.persist(category)` — товар утащится cascade
(`cascade = ALL` на `Category.products`). Возвращайте id категории.
Тест перехватывает SQL вокруг вызова и проверяет: ровно по одному
INSERT `categories` и `products`, INSERT категории РАНЬШЕ INSERT
товара (cascade не ломает порядок «родитель раньше ребёнка»),
и что в БД товар привязан к категории.
- Стартовый код:
```java
// ActionQueueService.java (метод добавляется)
    // TODO: тема 25, задание 09
    // Long saveCategoryWithNewProduct(String categoryName, String productName)
    // одна транзакция: граф Category + Product (price 200.00,
    // stockQuantity 10) в памяти, ОДИН em.persist(category);
    // вернуть id категории
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t25.TASK09Test#cascadePersistKeepsParentBeforeChild
```
- Критерий приёмки:
Тест проходит: в перехваченном SQL ровно один INSERT `categories`
и один INSERT `products`, родитель вставлен раньше ребёнка;
в БД у категории 1 товар.
- Подсказка (не решение):
`persist` каскадируется только к NEW-сущностям (здесь граф весь
новый — каскад сработает). Порядок «родитель раньше ребёнка»
для IDENTITY-ключей определяется тем, что INSERT родителя
выполняется при его persist и только после этого у ребёнка
есть что вписать в FK. Если вы сначала persist-ите товар —
убедитесь, что FK не окажется висящей: проще держать граф
«родитель сверху» и persist-ить его.
