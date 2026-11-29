# Задание 10. Ловушка: fetch join + Pageable и её решение
- Тема: N+1
- Difficulty: 10/10
- Что нужно сделать:
Покажите на данных, почему «лечение» N+1 fetch join'ом ломает
пагинацию, и реализуйте корректный способ. Тест сам (без вашего
кода) демонстрирует обе половинки ловушки:
- count-запрос запроса с join'ом считает JOINED-СТРОКИ: для 3
  категорий (2 + 2 + 0 товаров) `select count(c) from Category c
  left join c.products` вернёт 5 (2 + 2 + 1 строка пустой
  категории), а не 3 — totalPages/totalElements неверны;
- ограничение строк в Hibernate 6.4 по fetch join'у накладывается
  на УНИКАЛЬНЫЕ сущности, поэтому содержимое страницы из join-
  запроса корректно — ломается именно метаданные.
ВАШ артефакт: метод `Page<Category> pageCategoriesWithProducts(Pageable)`
в `ProductService` — двухшаговая пагинация:
1) count по категориям (обычный count, без join'а);
2) id категорий страницы (страничный запрос по id);
3) левый fetch join по этим id — коллекции страницы одним доп.
запросом (N+1 отсутствует).
Тест проверяет обе страницы (size 2): totalElements = 3,
totalPages = 2, содержимое страниц и инициализированные коллекции,
и ровно 3 prepared statements на страницу.
- Стартовый код:
```java
// ProductService.java
@Service
@Transactional(readOnly = true)
public class ProductService {

    // TODO: тема 23, задание 10 — добавьте CategoryRepository
    // (и, при желании, вспомогательные методы репозитория)

    // TODO: тема 23, задание 10
    // Page<Category> pageCategoriesWithProducts(Pageable pageable)
    // count + id страницы + left join fetch по id
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t23.TASK10Test#joinFetchPageableTrapAndTwoStepSolution
```
- Критерий приёмки:
Тест проходит: страница 0 — 2 категории с инициализированными
коллекциями, totalElements = 3, 3 запроса; страница 1 — пустая
категория, hasNext = false, 3 запроса.
- Подсказка (не решение):
Разделите «сколько всего» (count по сущностям — join ему не нужен)
и «что показать на странице» (fetch join только по id страницы —
он короткий и предсказуемый). Так метаданные Page строятся по
истине, а коллекции грузятся одним доп. запросом.
