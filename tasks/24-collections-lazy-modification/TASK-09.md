# Задание 09. Detached Category: LIE и восстановление через merge
- Тема: Collections
- Difficulty: 9/10
- Что нужно сделать:
Добавьте в `CollectionBehaviorService` метод
`MergeRecoveryReport mergeDetachedAndRecover(Long categoryId)`:
(1) во внутренней транзакции загрузите `Category` по id, НЕ
касаясь коллекции; (2) после окончания транзакции обратитесь к
коллекции и перехватите исключение (simple name в отчёт);
(3) в новой транзакции выполните `em.merge` detached-сущности,
засекая prepared statements до и после обращения к коллекции
у управляемого экземпляра. Создайте record
`com.example.jpalab.dto.MergeRecoveryReport(String lieExceptionName,
int mergeSql, int accessSql, int productCount)` и верните отчёт.
Тест создаёт категорию с 2 товарами и проверяет: LIE был;
merge в этом стеке выполнил ровно 1 prepared statement
(загрузка при merge — ОДИН SELECT с left join на коллекцию
products); обращение к коллекции после merge SQL не выполнило
(0); размер коллекции — 2.
- Стартовый код:
```java
// CollectionBehaviorService.java
    // TODO: тема 24, задание 09
    // MergeRecoveryReport mergeDetachedAndRecover(Long categoryId)
    // tx1: em.find; снаружи: обращение к коллекции (LIE);
    // tx2: em.merge -> замер -> доступ к коллекции -> замер
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t24.TASK09Test#mergeRecoversDetachedCategory
```
- Критерий приёмки:
Тест проходит: в отчёте (`LazyInitializationException`, 1, 0, 2) —
merge в Hibernate 6.4 грузит управляемый экземпляр одним
join-запросом, и коллекция после merge уже загружена.
- Подсказка (не решение):
Не пытайтесь «починить» коллекцию до merge (например, загрузив
её в первой транзакции) — тогда LIE не будет, и первая проверка
упадёт. А если после merge обращение к коллекции «стоит» SQL,
проверьте, что замер `accessSql` — это РАЗНИЦА счётчиков после
merge и после обращения, а не общий счётчик.
