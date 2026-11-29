# Задание 02. UPDATE перезаписывает запись SLC
- Тема: second-level cache
- Difficulty: 2/10
- Что нужно сделать:
Добавьте в `BookCacheService` метод
`Book updatePrice(Long id, BigDecimal newPrice)` (`@Transactional`):
загрузите книгу (`em.find`), установите новую цену и верните сущность
(commit выполнит UPDATE). Проверьте, что после UPDATE следующий
`findById` в новой транзакции отдаёт НОВОЕ значение и не выполняет SQL
— запись SLC перезаписана «на месте».
- Стартовый код:
```java
// BookCacheService.java — TODO: добавить метод
// Загрузить сущность, установить newPrice, вернуть её.
@Transactional
public Book updatePrice(Long id, BigDecimal newPrice) {
    // ...
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t22.TASK02Test#updateInTransactionRewritesCacheEntryInPlace
```
- Критерий приёмки:
Тест проходит: после `updatePrice` (commit) повторный `findById`
в новой транзакции возвращает обновлённую цену и выполняет 0 SQL
(запись SLC актуальна, а не устаревшая).
- Подсказка (не решение):
При READ_WRITE/TRANSACTIONAL при flush UPDATE Hibernate не только
пишет в БД, но и обновляет запись региона (с новой версией). Поэтому
второй уровень не отдаёт старую цену — в отличие от внешнего
JDBC-изменения (см. TASK-04).
