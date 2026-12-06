# Задание 10. Ловушка: запись во fragment без транзакции теряется

- Тема: Custom repository implementations
- Difficulty: 10/10
- Что нужно сделать:
  1. Добавьте в `ProductRepositoryCustom` сигнатуру:
     `int bumpStockInCategory(String categoryName, int delta);`
  2. Реализуйте в `ProductRepositoryImpl`:
     - запросом загрузите ВСЕ товары категории (managed-экземпляры);
     - у каждого увеличьте `stockQuantity` на `delta`;
     - верните число изменённых товаров.
     Изменение ОБЯЗАТЕЛЬНО должно попасть в БД.
  ЛОВУШКА (проверена экспериментально, см. README темы): методы из
  `ProductRepositoryCustom` вызываются через прокси БЕЗ транзакции.
  Чтение молча работает (автокоммит каждого запроса), но
  `em.find` + изменение БЕЗ `@Transactional` — молча ТЕРЯЕТСЯ:
  исключений нет, а в БД старые значения. Поэтому метод реализации
  должен сам обеспечить транзакцию — `@Transactional` на методе
  (бин фрагмента при этом проксируется, коммит и dirty-checking
  flush происходят внутри вызова).
  Тест проверяет (фикстура T34-A: stocks 1, 4, 1; delta = 10):
  возврат 3; в БД stocks 11, 14, 11 (native-SELECT); чужая
  T34-B не тронута (1, 2); в SQL-логе 1 `select` + 3 row-level
  `update products` (flush dirty-граф на commit). Без `@Transactional`
  stocks останутся 1, 4, 1 — тест красный.
- Стартовый код (добавить в `ProductRepositoryImpl`):

```java
    /**
     * Тема 34, задание 10: stockQuantity каждого товара категории
     * увеличивается на delta; вернуть число изменённых товаров.
     * Изменение должно сохраниться в БД (помните: у fragment-метода
     * транзакции НЕТ — обеспечьте её сами).
     */
    public int bumpStockInCategory(String categoryName, int delta) {
        // TODO: тема 34, задание 10
        throw new UnsupportedOperationException("TASK-10");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t34.TASK10Test#fragmentWriteNeedsOwnTransaction
```

- Критерий приёмки:
  - тест зелёный;
  - возврат 3; в БД T34-A1 = 11, T34-A2 = 14, T34-A3 = 11;
  - T34-B без изменений (1 и 2);
  - SQL: 1 `select` + 3 row-level `update products`.
- Подсказка (не решение):
  сначала проверьте себя: уберите `@Transactional`, запустите тест
  и смотрите, ПОЧЕМУ он падает — ни одного исключения не будет,
  потеряется только данные; именно это и есть «тихая» часть ловушки.
