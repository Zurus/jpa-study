# Задание 03. Обращение к LAZY-коллекции после транзакции
- Тема: Collections
- Difficulty: 3/10
- Что нужно сделать:
Добавьте в `CollectionBehaviorService` метод
`String accessAfterTransaction(Long categoryId)`: во ВНУТРЕННЕЙ
транзакции загрузите `Category` (не касаясь коллекции), дождитесь
окончания транзакции, затем снаружи обращитесь к коллекции
`products`. Перехватите брошенное исключение и верните его
`getClass().getSimpleName()` (если исключения не будет — верните
`"NO_EXCEPTION"`). Тест создаёт категорию с 1 товаром и проверяет,
что метод вернул имя ожидаемого исключения.
- Стартовый код:
```java
// CollectionBehaviorService.java
    // TODO: тема 24, задание 03
    // String accessAfterTransaction(Long categoryId)
    // tx1: em.find (без обращения к коллекции); ПОСЛЕ конца tx1:
    // обращение к коллекции, перехват исключения, вернуть simple name
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t24.TASK03Test#lazyAccessAfterTransactionEnds
```
- Критерий приёмки:
Тест проходит: обращение к LAZY-коллекции после конца транзакции
бросает исключение, и метод вернул `LazyInitializationException`
(именно его simple name, без пакета).
- Подсказка (не решение):
Признак «после транзакции» — не комментарий, а граница
`TransactionTemplate`: обращение должно выполняться ВНЕ
`tx.execute(...)`. Если вместо исключения вы получаете данные —
вызов оказался внутри транзакции, и Hibernate спокойно выполнил
отложенный SELECT.
