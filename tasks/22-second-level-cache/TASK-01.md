# Задание 01. Сущность во втором уровне кэша
- Тема: second-level cache
- Difficulty: 1/10
- Что нужно сделать:
Включите second-level cache для сущности `Book`: добавьте на класс
аннотацию `@org.hibernate.annotations.Cache(usage = ...)`
(подберите стратегию, при которой запись обновляется при изменениях —
см. TASK-08). Создайте сервис `com.example.jpalab.service.BookCacheService`
(`@Service`, `@PersistenceContext EntityManager`) с методом
`Book findById(Long id)` (`@Transactional`), который возвращает
`em.find(Book.class, id)`.
- Стартовый код:
```java
// Book.java — до (стартовый код):
@Entity
@Table(name = "books")
public class Book { ... }

// Book.java — после:
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

@Cache(usage = ...) // TODO: аннотация (стратегию подберите сами — см. TASK-08)
@Entity
@Table(name = "books")
public class Book { ... }

// BookCacheService.java — TODO: создать класс
@Service
public class BookCacheService {

    @PersistenceContext
    private EntityManager em;

    // TODO: em.find(Book.class, id)
    @Transactional
    public Book findById(Long id) {
        // ...
    }
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t22.TASK01Test#entityIsServedFromSecondLevelCacheAcrossTransactions
```
- Критерий приёмки:
Тест проходит: первый `findById` в новой транзакции выполняет 1
SELECT (промах региона), второй `findById` в ДРУГОЙ транзакции — 0
SQL (hit), а статистика региона сущности показывает ровно
miss=1, hit=1, put=1.
- Подсказка (не решение):
Во втором уровне записи живут в регионе на весь `SessionFactory`,
поэтому «повторный find без SQL» здесь проявляется только в ДРУГОЙ
транзакции (другой persistence context). В Hibernate 6.4 аннотация
называется `@Cache`, а не `@Cacheable` (Hibernate 5), и без
явного `usage` кэш не включается.
