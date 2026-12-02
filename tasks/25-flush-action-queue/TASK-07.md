# Задание 07. Перенос товара: один UPDATE FK
- Тема: Flush и ActionQueue
- Difficulty: 7/10
- Что нужно сделать:
Добавьте в `ActionQueueService` метод
`Long moveProductToCategory(Long productId, String toCategoryName)`.
В одной транзакции: загрузите товар `em.find`, найдите целевую
категорию по имени (JPQL), выставьте `p.setCategory(newCat)`
и добавьте товар в коллекцию `newCat.getProducts().add(p)`.
Возвращайте id товара. Тест создаёт категории FROM (1 товар)
и TO (0), перехватывает SQL и проверяет: ровно ОДИН UPDATE
`products` (смена FK), INSERT и DELETE `products` отсутствуют,
в БД FK указывает на новую категорию.
- Стартовый код:
```java
// ActionQueueService.java (метод добавляется)
    // TODO: тема 25, задание 07
    // Long moveProductToCategory(Long productId, String toCategoryName)
    // одна транзакция: em.find товара, JPQL-поиск новой категории,
    // p.setCategory(newCat), newCat.getProducts().add(p);
    // вернуть id товара
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t25.TASK07Test#movedProductOnlyGetsFkUpdate
```
- Критерий приёмки:
Тест проходит: в перехваченном SQL ровно один UPDATE `products`,
INSERT/DELETE `products` отсутствуют; в БД товар в новой
категории, старой категории товара не осталось.
- Подсказка (не решение):
Перенос — это изменение поля managed-сущности, значит
EntityUpdateAction (UPDATE FK). Не пытайтесь «перенести» через
delete + insert — тест увидит это по лишним DELETE/INSERT.
И главное: при `orphanRemoval = true` вынимать товар из старой
коллекции (`oldCat.getProducts().remove(p)`) нельзя — вынимание
«взрослого» элемента означает удаление, а не перенос (тема
задания 08). Старая коллекция не читается и не трогается:
источник правды — FK.
