# Задание 09. flush ≠ clear: UPDATE записан, сущность остаётся managed
- Тема: first-level cache
- Difficulty: 9/10
- Что нужно сделать:
Метод `ProductCacheService#flushKeepsEntityManaged(Long id,
BigDecimal newPrice)` (`@Transactional`) загружает товар по id,
изменяет цену на `newPrice`, выполняет `em.flush()`, загружает товар
по id снова и возвращает сущность.
- Стартовый код:
```java
// TODO: find -> изменить цену -> em.flush() -> find -> вернуть.
// Важно: clear() вызывать НЕ нужно.
@Transactional
public Product flushKeepsEntityManaged(Long id, BigDecimal newPrice) {
    // ...
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t21.TASK09Test#flushWritesUpdateButKeepsEntityManaged
```
- Критерий приёмки:
Тест проходит: в окне метода ровно 2 SQL (1 SELECT загрузка + 1 UPDATE
flush; повторный find — без SQL), `em.find` в тесте возвращает ту же
инстанцию (сущность по-прежнему в PC), и после commit в таблице новая
цена.
- Подсказка (не решение):
`em.flush()` отправляет накопленные изменения (UPDATE) в БД в рамках
текущей транзакции, но persistence context при этом НЕ сбрасывается:
инстанция остаётся managed и продолжает жить в identity map, поэтому
повторная загрузка по id не выполняет SELECT. Не путайте flush
(«записать изменения») с clear («забыть сущности»).
