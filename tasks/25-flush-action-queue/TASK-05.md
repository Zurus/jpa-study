# Задание 05. Смешанная транзакция: INSERT → UPDATE → DELETE
- Тема: Flush и ActionQueue
- Difficulty: 5/10
- Что нужно сделать:
Добавьте в `ActionQueueService` метод
`void mixedActions(String newCategoryName, Long modifyProductId,
BigDecimal newPrice, Long removeProductId)`. В одной транзакции:
persist-ите новую пустую `Category` (`newCategoryName`); загрузите
`em.find(modifyProductId)` и поменяйте его price сеттером;
загрузите `em.find(removeProductId)` и удалите `em.remove`.
Тест создаёт категорию с двумя товарами, перехватывает SQL вокруг
вызова и проверяет относительный порядок: INSERT `categories`
раньше UPDATE `products`, UPDATE раньше DELETE `products`,
а в БД: новая категория есть, цена изменена, удалённого товара нет.
- Стартовый код:
```java
// ActionQueueService.java (метод добавляется)
    // TODO: тема 25, задание 05
    // void mixedActions(String newCategoryName, Long modifyProductId,
    //                   BigDecimal newPrice, Long removeProductId)
    // одна транзакция: persist(new Category);
    // em.find(modifyProductId).setPrice(newPrice);
    // em.remove(em.find(removeProductId))
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t25.TASK05Test#mixedActionsRunInInsertUpdateDeleteOrder
```
- Критерий приёмки:
Тест проходит: в перехваченном SQL порядок
«INSERT categories → UPDATE products → DELETE products» выдержан
(индексы строго возрастают), и итог в БД верный для всех трёх
сущностей.
- Подсказка (не решение):
Порядок групп действий (insert-группа → update-группа →
delete-группа) задаёт ActionQueue, а не порядок ваших вызовов
persist/setPrice/remove в коде: попробуйте поменять в коде порядок
операций — SQL-порядок групп всё равно будет тем же. Вы управляете
только СОДЕРЖИМЫМ групп, не их взаимным порядком.
