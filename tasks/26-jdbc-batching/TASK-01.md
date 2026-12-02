# Задание 01. saveAll без батчинга: 20 строк = 20 SQL-выражений
- Тема: JDBC batching и saveAll()
- Difficulty: 1/10
- Что нужно сделать:
Создайте сервис `com.example.jpalab.service.JdbcBatchingService`
(имя бина — `jdbcBatchingService`) и метод
`int saveMoves(int n)`. В одной транзакции
(`TransactionTemplate`) сохраните через `saveAll` n движений
`StockMove.of("T26-01", i)` (i от 0 до n-1) и верните число
сохранённых строк. В `application.properties` батчинг НЕ включён —
это базовая линия темы: тест перехватывает SQL (SqlCapture)
вокруг вызова и проверяет, что каждый INSERT отправлен отдельным
SQL-выражением, и что в БД ровно n строк.
- Стартовый код:
```java
// JdbcBatchingService.java
@Service("jdbcBatchingService")
public class JdbcBatchingService {

    @PersistenceContext
    private EntityManager em;

    private final StockMoveRepository moveRepository;
    private final StockMoveIdentityRepository identityRepository;
    private final StockNoteRepository noteRepository;
    private final ProductRepository productRepository;
    private final TransactionTemplate tx;

    public JdbcBatchingService(StockMoveRepository moveRepository,
                               StockMoveIdentityRepository identityRepository,
                               StockNoteRepository noteRepository,
                               ProductRepository productRepository,
                               PlatformTransactionManager tm) {
        this.moveRepository = moveRepository;
        this.identityRepository = identityRepository;
        this.noteRepository = noteRepository;
        this.productRepository = productRepository;
        this.tx = new TransactionTemplate(tm);
    }

    // TODO: тема 26, задание 01
    // int saveMoves(int n)
    // одна транзакция: saveAll n штук StockMove.of("T26-01", i), вернуть n
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t26.TASK01Test#oneSqlStatementPerRowByDefault
```
- Критерий приёмки:
Тест проходит: в перехваченном SQL ровно 20 выражений
`insert into stock_moves ...` (по одному на строку — без батчинга
каждая строка уезжает в базу отдельным prepared statement),
метод вернул 20, а в таблице ровно 20 строк.
- Подсказка (не решение):
`saveAll` сам по себе ничего не «упаковывает»: репозиторий
просто persist-ит каждую сущность, а SQL выполняется при flush
(commit транзакции). Пока `hibernate.jdbc.batch_size` не задан,
flush отправляет каждое DML-выражение отдельно — и перехват
показывает ровно по одному INSERT на строку.
