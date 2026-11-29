# Задание 04. Сравнение: JOIN FETCH против @EntityGraph
- Тема: N+1
- Difficulty: 4/10
- Что нужно сделать:
Сравните два способа из заданий 02 и 03 на одном сценарии. Создайте
record-DTO `com.example.jpalab.dto.CategoryFetchComparison` с двумя
компонентами `List<String> fetchJoinPairs` и `List<String>
entityGraphPairs` (имена компонентов — как в тесте). Добавьте в
`ProductService` метод
`CategoryFetchComparison categoryLoadingComparison()`: загрузить
категории с товарами обоими способами и сложить пары вида
«имяКатегории::имяТовара», отсортированные.
Способ 1 — ваш метод из задания 02
(`findAllWithProductsJoined()`). Способ 2 — ваш метод из задания 03
(`findByNameStartingWith("")` — пустой префикс выбирает все
категории). Тест проверяет: обе пары списков совпадают с
ожидаемым набором пар, в окне метода — ровно 2 запроса (по одному
на способ).
- Стартовый код:
```java
// CategoryFetchComparison.java (новый файл, пакет com.example.jpalab.dto)
// TODO: тема 23, задание 04
public record CategoryFetchComparison(List<String> fetchJoinPairs,
                                      List<String> entityGraphPairs) {
}

// ProductService.java
// TODO: тема 23, задание 04
// CategoryFetchComparison categoryLoadingComparison()
// пара "имяКатегории::имяТовара", обе стороны отсортированы
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t23.TASK04Test#compareJoinFetchAndEntityGraph
```
- Критерий приёмки:
Тест проходит: каждая фаза (наивный цикл, join fetch, entity graph,
сравнение) делает 4, 1, 1 и 2 запроса соответственно; два списка
пар в record'е равны ожидаемому набору (пустая категория пар не
даёт, но в результатах фаз B и C присутствует).
- Подсказка (не решение):
Смысл задания — в наблюдении: для этого сценария два инструмента
дадут одинаковое число запросов и одинаковые данные. Разница —
в форме: @Query живёт в репозитории и виден в тексте JPQL,
@EntityGraph — декларативная аннотация, применимая к любому
методу, включая derived.
