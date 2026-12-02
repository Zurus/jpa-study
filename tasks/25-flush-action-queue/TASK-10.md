# Задание 10. Удаление категории с товарами: дети раньше родителя
- Тема: Flush и ActionQueue
- Difficulty: 10/10
- Что нужно сделать:
Добавьте в `ActionQueueService` метод
`void removeCategoryCascade(Long categoryId)`. В одной транзакции:
`em.find(categoryId)` и `em.remove(category)`. Больше ничего делать
не нужно: `cascade = ALL` + `orphanRemoval = true` на
`Category.products` строят очередь действий сами. Тест создаёт
категорию с двумя товарами (у одного есть тег), перехватывает SQL
вокруг вызова и проверяет: ровно один DELETE `categories`, ровно
два DELETE `products`, и ВСЕ DELETE товаров выполнены РАНЬШЕ
DELETE категории (иначе FK `products.category_id` осталась бы
висящей); в БД нет ни категории, ни её товаров.
- Стартовый код:
```java
// ActionQueueService.java (метод добавляется)
    // TODO: тема 25, задание 10
    // void removeCategoryCascade(Long categoryId)
    // одна транзакция: em.find(categoryId) + em.remove
    // (очередь действий построит cascade-конфигурация сущностей)
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t25.TASK10Test#childrenDeletedBeforeParent
```
- Критерий приёмки:
Тест проходит: в перехваченном SQL один DELETE `categories`
и два DELETE `products`; последний DELETE `products` стоит РАНЬШЕ
DELETE `categories`; в БД категории и её товаров нет.
- Подсказка (не решение):
Это «ловушка» темы: если бы Hibernate удалил категорию первой,
FK-инвариант нарушился бы. ActionQueue решает это порядком
групп: EntityDeleteAction детей (orphanRemoval по cascade-
удаляемому родителю) стоят в delete-группе раньше родителя —
Hibernate знает, что children-строки зависят от parent.
Не удаляйте товары вручную `em.remove(p)` — один `em.remove`
категории достаточен, и вручную вы, скорее всего, только
испортите порядок/счётчик.
