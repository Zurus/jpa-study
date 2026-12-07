# Задание 10. Опасность setItems()

- Тема: Collection synchronization from DTO
- Difficulty: 10/10
- Что нужно сделать: добавьте в `ProductItemsSyncService` метод
  `Object[] naiveReplaceAll(Long productId,
  List<ProductItemDto> incoming)` — намеренное воспроизведение
  антипаттерна «полная замена коллекции»:
  1. native-SELECT'ом зафиксируйте id элементов продукта до вызова;
  2. в транзакции: `em.find(Product.class, productId)`, соберите
     НОВЫЕ transient `ProductItem` из DTO (id ставится, если в DTO
     есть, `setProduct` — обязателен) и вызовите
     `product.setItems(новыйСписок)`; commit;
  3. исключение commit (если оно будет) поймайте (try/catch
     вокруг `TransactionTemplate.execute`);
  4. native-SELECT'ом зафиксируйте id элементов после вызова.
  Верните `Object[]{committed, errorMessage, idsBefore, idsAfter}`
  — boolean, String (null при успехе), два `List<Long>` по
  возрастанию.
  Почему это опасно (объяснение фиксируется поведением): на
  маппинге `cascade = ALL + orphanRemoval` (= all-delete-orphan)
  REPLACEMENT коллекции запрещён — при flush commit падает с
  `HibernateException` «A collection with cascade="all-delete-orphan"
  was no longer referenced by the owning entity instance»
  (Spring оборачивает в `JpaSystemException`); транзакция
  откатывается целиком — выполнившиеся до падения INSERTы
  transient-элементов не фиксируются, DELETE не выполнялся,
  состояние БД не изменилось. На маппинге **без** orphanRemoval
  тот же приём не падает, но даёт молчаливое расхождение: старые
  строки остаются, новые добавляются — дубликаты. Правильный
  паттерн — изменение управляемой коллекции на месте (remove/add),
  как в `synchronizeItems` (задания 01–08).
  Тест создаёт товар с `A`, `B`, вызывает `naiveReplaceAll` со
  списком `[DTO(null,"A"), DTO(null,"B")]` и проверяет:
  committed == false; сообщение содержит `no longer referenced`;
  ids до и после — `[a, b]` (откат); в перехваченном SQL: 0
  DELETE и 2 INSERT (выполнены, но откатились).
- Стартовый код:

```java
    /**
     * Тема 36, задание 10: антипаттерн setItems() — полная замена
     * коллекции новыми transient-элементами. Зафиксировать исход:
     * committed (false при падении commit), сообщение исключения,
     * id до/после.
     * Вернуть Object[]{committed, errorMessage, idsBefore, idsAfter}.
     */
    public Object[] naiveReplaceAll(Long productId, List<ProductItemDto> incoming) {
        // TODO: тема 36, задание 10
        throw new UnsupportedOperationException("TASK-10");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t36.TASK10Test#naiveSetItemsReplacesAll
```

- Критерий приёмки:
  - тест зелёный;
  - committed == false, сообщение исключения содержит
    `no longer referenced`;
  - id до и после вызова совпадают (`[a, b]`) — состояние БД не
    изменилось (откат);
  - в перехваченном SQL: 0 `delete from product_items`,
    2 `insert into product_items` (откатились вместе с
    транзакцией).
- Подсказка (не решение):
  «заменить контейнер» — не «изменить содержимое»: для
  all-delete-orphan коллекция — часть состояния, и Hibernate
  требует изменять именно загруженный контейнер (clear/add).
