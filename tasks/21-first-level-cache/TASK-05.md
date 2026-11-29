# Задание 05. em.detach(): изменение detached-инстанции теряется
- Тема: first-level cache
- Difficulty: 5/10
- Что нужно сделать:
Метод `ProductCacheService#reloadAfterDetach(Long id)`
(`@Transactional`) загружает товар по id, выполняет
`em.detach(сущность)`, изменяет цену у DETACHED-инстанции (например,
на 66.00), загружает товар по id снова и возвращает НОВУЮ сущность.
- Стартовый код:
```java
// TODO: find -> em.detach -> изменить цену у detached -> find ->
// вернуть вторую (перезагруженную) сущность.
@Transactional
public Product reloadAfterDetach(Long id) {
    // ...
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t21.TASK05Test#detachedChangeIsLostOnReload
```
- Критерий приёмки:
Тест проходит: всего 2 SELECT (первая загрузка + загрузка после
detach), цена возвращённой сущности — исходная из БД (изменение
detached-инстанции не попало в результат), и после commit в таблице
тоже исходная цена.
- Подсказка (не решение):
После `em.detach(...)` Hibernate перестаёт отслеживать инстанцию:
её мутации никуда не фиксируются (нет UPDATE ни при flush, ни при
commit). Повторный find по id создаёт НОВУЮ инстанцию из строки БД —
там только «чистые» данные.
