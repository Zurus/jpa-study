# Задание 04. em.clear(): повторная загрузка после сброса PC
- Тема: first-level cache
- Difficulty: 4/10
- Что нужно сделать:
Метод `ProductCacheService#reloadAfterClear(Long id)`
(`@Transactional`) загружает товар по id, выполняет `em.clear()`,
загружает товар по id снова и возвращает перезагруженную сущность.
- Стартовый код:
```java
// TODO: find -> em.clear() -> find -> вернуть вторую сущность.
@Transactional
public Product reloadAfterClear(Long id) {
    // ...
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t21.TASK04Test#clearForcesReloadFromDatabase
```
- Критерий приёмки:
Тест проходит: Hibernate Statistics показывают ровно 2 SELECT
(первая загрузка + загрузка после clear), а `em.find` в тесте
возвращает ту же инстанцию, что вернул ваш метод (она снова в PC).
- Подсказка (не решение):
`em.clear()` отсоединяет ВСЕ сущности persistence context и сбрасывает
identity map. После него любой find по id снова идёт в БД — в отличие
от повторного find без clear, который был бы hit по кэшу (0 SQL).
