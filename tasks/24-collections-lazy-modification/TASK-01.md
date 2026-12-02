# Задание 01. Фазы LAZY-загрузки @OneToMany-коллекции
- Тема: Collections
- Difficulty: 1/10
- Что нужно сделать:
Создайте сервис `com.example.jpalab.service.CollectionBehaviorService`
(имя бина — `collectionBehaviorService`) и метод
`LazyLoadPhases lazyLoadPhases(Long categoryId)`. В одной
транзакции (`TransactionTemplate`): загрузите `Category` по id
(`em.find`), засеките число prepared statements, затем сделайте
ПЕРВОЕ обращение к LAZY-коллекции `products` (`size()`) и засеките
число снова. Создайте record
`com.example.jpalab.dto.LazyLoadPhases(int sqlBeforeAccess,
int collectionSize, int sqlAfterAccess)` и верните его.
Тест создаёт категорию с 2 товарами и проверяет фазы: до обращения
— 1 SQL (только категория), размер — 2, после обращения — 2 SQL.
- Стартовый код:
```java
// CollectionBehaviorService.java
@Service("collectionBehaviorService")
public class CollectionBehaviorService {

    private final TransactionTemplate tx;

    @PersistenceContext
    private EntityManager em;

    public CollectionBehaviorService(PlatformTransactionManager tm) {
        this.tx = new TransactionTemplate(tm);
    }

    private Statistics stats() {
        return em.unwrap(Session.class).getSessionFactory().getStatistics();
    }

    // TODO: тема 24, задание 01
    // LazyLoadPhases lazyLoadPhases(Long categoryId)
    // в одной транзакции: em.find -> замер -> c.getProducts().size() -> замер
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t24.TASK01Test#lazyLoadPhasesOfOneToManyCollection
```
- Критерий приёмки:
Тест проходит: в отчёте (1, 2, 2) — загрузка категории стоит 1 SQL
без коллекции (LAZY работает), первое обращение добавило ровно
один SELECT и дало данные.
- Подсказка (не решение):
`Statistics` глобальные для SessionFactory, поэтому `stats().clear()`
сделайте после `em.clear()`, но ДО `em.find` — иначе в замеры
попадут лишние вызовы. Замерять нужно `getPrepareStatementCount()`,
а не «строки в логе».
