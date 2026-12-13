# Задание 06. Стабильный курсор против сдвига OFFSET

- Тема: Keyset pagination
- Difficulty: 6/10
- Что нужно сделать: добавить метод
  `Object[] stabilityAfterDelete(String categoryName, Long idToDelete,
  int offsetPageNumber, Long cursorId, int size)` — демонстрация главного
  свойства keyset-пагинации. Внутри ОДНОЙ транзакции: (1) прочитать keyset-
  страницу после `cursorId` и OFFSET-страницу №`offsetPageNumber`;
  (2) удалить товар `idToDelete` (он находится ДО курсора);
  (3) перечитать обе страницы и вернуть
  `Object[]{keysetBefore, keysetAfter, offsetBefore, offsetAfter}`
  (четыре `List<Long>`).
- Стартовый код:
```java
    /**
     * Тема 35, задание 06: устойчивость к удалению строки до курсора.
     * Возврат: Object[]{keysetBefore, keysetAfter, offsetBefore, offsetAfter}.
     */
    public Object[] stabilityAfterDelete(String categoryName, Long idToDelete,
                                         int offsetPageNumber, Long cursorId, int size) {
        // TODO: тема 35, задание 06
        throw new UnsupportedOperationException("TASK-06");
    }
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t35.TASK06Test#stabilityAfterDelete
```
- Критерий приёмки:
  - `keysetAfter` равно `keysetBefore` — страница закреплена значением курсора;
  - `offsetAfter` НЕ равно `offsetBefore` — OFFSET-страница «сдвинулась»:
    строка, уже показанная на предыдущей странице, появилась повторно,
    а последняя строка «потерялась»;
  - ровно один `DELETE FROM products`; строка физически удалена к концу
    транзакции; чтения — минимум 4 SELECT.
- Подсказка (не решение): удаление сработает для последующих JPQL-чтений
  только внутри одной транзакции (auto-flush перед запросом); используйте
  `em.remove` сущности, полученной через `em.find`.
