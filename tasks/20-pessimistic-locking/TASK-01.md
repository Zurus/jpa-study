# TASK-01. Первая строковая блокировка: PESSIMISTIC_WRITE

Тема: пессимистичная блокировка. Сложность: 1/10.

## Что делать

Добавить метод в `com.example.jpalab.repository.ProductRepository`:

```java
Optional<Product> findByNamePessimisticWrite(String name);
```

Поиск товара по имени с пессимистичной блокировкой строки уровня
`PESSIMISTIC_WRITE`. Метод вызывается из открытой транзакции
(в тестах — из блока `TransactionTemplate`); во время транзакции
строка товара заблокирована для блокирующих запросов других
транзакций, блокировка снимается на commit/rollback.

## Как проверить

```bash
mvn -Dtest=com.example.jpalab.tasks.t20.TASK01Test#pessimisticWriteLockBlocksConcurrentLockedRead
```

## Критерии

- блокирующий поиск внутри открытой транзакции возвращает товар;
- конкурентный блокирующий поиск той же строки из другой транзакции
  не завершается, пока первая транзакция открыта;
- после commit первой транзакции конкурентный поиск завершается и
  возвращает тот же товар;
- обычный `findById` (без `@Lock`) в этой задаче не подходит: он строку
  не блокирует, и конкурентный поиск не будет ждать.

## Подсказка

`@Lock(LockModeType.PESSIMISTIC_WRITE)` + `@Query` («select p from
Product p where p.name = :name») — Spring Data добавит к SELECT
`FOR UPDATE`. Строка под блокировкой — до конца транзакции, а не до
конца метода.
