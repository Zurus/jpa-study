# Задание 03. Bulk delete неактивных Products

- Тема: Batch update и массовые операции
- Difficulty: 3/10
- Что нужно сделать:
  1. В сервисе `ProductBatchService` реализуйте метод
     `int removeInactive(String prefix)` — массовое удаление
     неактивной части партии:
     - в одной транзакции выполните bulk DELETE из
       `ProductBatchRepository#deleteInactiveByPrefix(prefix)`
       (контракт — в README: `status = INACTIVE` и имя из партии);
     - верните число удалённых строк.
- Суть: «очистка каталога» — batch-операция, а не цикл
  `repository.deleteById`: один SQL-DELETE на всю выборку по
  статусу; ACTIVE и DISCONTINUED строки партии выживают.
- Тест создаёт 6 товаров `T44-03-…`: 3 с status INACTIVE
  (P1–P3), 2 ACTIVE (A1–A2), 1 DISCONTINUED (D1), вызывает
  `removeInactive("T44-03-%")` и проверяет: возвращено 3; в БД
  остались ровно A1, A2, D1; в SQL-логе ровно 1 выражение
  `delete from products`.
- Стартовый код (добавить в `ProductBatchService`):

```java
    /**
     * Задание 03: bulk delete неактивных товаров партии.
     */
    public int removeInactive(String prefix) {
        // TODO: одна транзакция:
        //       batchRepository.deleteInactiveByPrefix(prefix);
        //       вернуть число удалённых строк.
        throw new UnsupportedOperationException("TASK-03");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t44.TASK03Test#bulkDeleteRemovesOnlyInactive
```

- Критерий приёмки:
  - тест зелёный;
  - `removeInactive("T44-03-%")` → 3;
  - в БД остались ровно товары A1 (ACTIVE), A2 (ACTIVE), D1
    (DISCONTINUED);
  - в SQL-логе вокруг вызова ровно 1 `delete from products`.
- Подсказка (не решение):
  условие статуса уже зашито в bulk-метод репозитория из контракта
  README — сервису остаётся только вызвать его в транзакции.
