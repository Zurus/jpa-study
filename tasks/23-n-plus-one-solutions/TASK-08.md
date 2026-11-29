# Задание 08. @BatchSize: сворачивание LAZY-коллекций в IN-батчи
- Тема: N+1
- Difficulty: 8/10
- Что нужно сделать:
Два артефакта:
1) Поставьте аннотацию `@BatchSize(size = 2)` на поле `products`
сущности `Tag` (mappedBy-сторона @ManyToMany). ВНИМАНИЕ: это
аннотация HIBERNATE `org.hibernate.annotations.BatchSize`, и в
Hibernate 6.4 её атрибут называется `size` (НЕ `batchSize` —
`@BatchSize(batchSize = 2)` не скомпилируется).
2) Добавьте в `ProductTagService` метод
`List<String> allTagProductNames()`: наивный цикл «все теги + для
каждого `tag.getProducts()`», строки вида «имяТега::имяТовара».
Тест создаёт 5 тегов (у первого — 2 товара, у остальных по одному)
и проверяет: все 6 пар на месте и в окне замера ровно 4 prepared
statements — 1 SELECT по тегам + 3 IN-батча (5 коллекций / по 2 id).
Без аннотации этот же цикл дал бы 1 + 5 = 6.
- Стартовый код:
```java
// Tag.java
    @ManyToMany(mappedBy = "productTags")
    // TODO: тема 23, задание 08 — @BatchSize(size = 2)
    @Builder.Default
    private Set<Product> products = new HashSet<>();

// ProductTagService.java
@Service
public class ProductTagService {

    @PersistenceContext
    private EntityManager entityManager;

    // TODO: тема 23, задание 08
    // List<String> allTagProductNames()
    // все теги + цикл по tag.getProducts(), строки "тег::товар"
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t23.TASK08Test#batchSizeCollapsesLazyCollectionQueries
```
- Критерий приёмки:
Тест проходит: все 6 пар «тег::товар» в результате, в окне замера
ровно 4 prepared statements (1 + ceil(5 / 2)) — N не исчез, но
свернулся в батчи.
- Подсказка (не решение):
@BatchSize не меняет запрос «по одной коллекции» — он меняет
ПОЛИТИКУ: когда Hibernate встречает несколько несинициализированных
коллекций одного роля в одном persistence context, он собирает
их id в IN-список по `size` штук. Это паллиатив (запросов всё
равно больше одного), но предсказуемый и настраиваемый; compare
с fetch join'ом: тот уместен, когда коллекция нужна ВСЕГДА,
batch — когда нужна не всегда, но тогда, когда нужна, сразу
у многих сущностей.
