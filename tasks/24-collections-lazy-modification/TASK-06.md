# Задание 06. Обход коллекций: наивный 1 + N против исправленного 1
- Тема: Collections
- Difficulty: 6/10
- Что нужно сделать:
Добавьте в `CollectionBehaviorService` метод
`TraversalReport compareNaiveAndFixed(String namePrefix)`:
фаза A (отдельная транзакция) — наивный обход: список категорий
по префиксу одним запросом, затем в цикле обращение к коллекции
каждой категории; засеките prepared statements. Фаза B (отдельная
транзакция) — исправленный обход: те же категории fetch join'ом
одним запросом; засеките. Создайте record
`com.example.jpalab.dto.TraversalReport(int naiveSql, int fixedSql,
List<Category> fixedCategories)` и верните отчёт (в третьей
компоненте — категории фазы B). Тест создаёт 4 категории
(2, 1, 1 и 0 товаров) и проверяет: наивный обход — ровно 5 SQL,
исправленный — ровно 1; возвращённые категории доступны вне
транзакции, суммарно 4 товара.
- Стартовый код:
```java
// CollectionBehaviorService.java
    // TODO: тема 24, задание 06
    // TraversalReport compareNaiveAndFixed(String namePrefix)
    // фаза A: plain select + цикл по getProducts() -> замер
    // фаза B: left join fetch -> замер, вернуть TraversalReport
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t24.TASK06Test#naiveTraversalVsFixedTraversal
```
- Критерий приёмки:
Тест проходит: в отчёте (5, 1); у всех 4 возвращённых категорий
коллекции загружены (доступ после транзакции безопасен),
суммарно 4 товара.
- Подсказка (не решение):
Фаза A — 5, а не 4: пустая коллекция тоже стоит SELECT. Между
фазами сбрасывайте `em.clear()` и `stats().clear()`, иначе фазы
«подсветят» друг друга через L1-кэш.
