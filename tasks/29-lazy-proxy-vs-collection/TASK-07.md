# Задание 07. Второе обращение к инициализированной коллекции: без SELECT

- Тема: LAZY proxy vs LAZY collection
- Difficulty: 7/10
- Что нужно сделать:
  1. Добавьте в сервис `LazyLoadingService` метод
     `secondAccessToInitializedCollection`.
  2. Реализуйте: в одной транзакции (`TransactionTemplate`)
     загрузите категорию `em.find(Category.class, categoryId)`,
     затем выполните ДВА последовательных использования коллекции —
     `int first = category.getProducts().size()` и
     `int second = category.getProducts().size()`; commit.
     Возвращайте `Object[] {first, second}`.
  Тест создаёт категорию с двумя товарами, перехватывает SQL вокруг
  вызова и проверяет: ровно ОДИН SELECT по таблице `products` (не
  два) — первое использование инициализирует коллекцию, а второе
  обращение читает уже загруженные из памяти данные: повторный
  SELECT внутри того же persistence context не выполняется; плюс
  один SELECT по таблице `categories` (общее число выражений — 2);
  оба размера равны 2 и между собой.
- Стартовый код:

```java
// LazyLoadingService.java (метод добавляется к заданию 06)
    /**
     * Тема 29, задание 07: одна транзакция —
     * em.find(Category.class, categoryId), затем ДВА последовательных
     * использования c.getProducts().size(); commit; вернуть
     * {размерПервый, размерВторой}.
     */
    public Object[] secondAccessToInitializedCollection(Long categoryId) {
        // TODO: тема 29, задание 07
        throw new UnsupportedOperationException("TASK-07");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t29.TASK07Test#secondAccessToInitializedCollectionExecutesNoSelect
```

- Критерий приёмки:
  - тест зелёный;
  - в перехваченном SQL ровно один SELECT по таблице `products`
    (второе обращение SQL не выполняет);
  - оба возвращённых размера равны 2.
- Подсказка (не решение):
  инициализация — одноразовое событие: после первого SELECT данные
  живут в памяти обёртки, и пока коллекция не выброшена из
  persistence context (конец транзакции, `clear()`), дальнейшие
  использования бесплатны — ровно как и чтение уже инициализированного
  прокси.
