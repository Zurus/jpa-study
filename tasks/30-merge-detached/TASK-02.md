# Задание 02. merge: возвращена управляемая копия

- Тема: merge() и detached entity
- Difficulty: 2/10
- Что нужно сделать:
  1. Добавьте в `MergeService` (создан в задании 01) метод
     `mergeReturnsManagedCopy`.
  2. Реализуйте:
     - tx1: `Product p = em.find(Product.class, productId)`; commit —
       инстанс detached;
     - `p.setName(newName)`;
     - tx2: `Product m = em.merge(p)`; commit.
     - Верните `Object[]{m != p, em.contains(m) ДО commit, m.getId()}`
       — (Boolean, Boolean, Long): копия отличается от переданного
       объекта, копия управляема, id копии.
  Тест сеет один товар, перехватывает SQL вокруг вызова и проверяет:
  все три факта — true, true, id == id товара; в SQL два SELECT по
  таблице `products` (загрузка в tx1 + загрузка строки merge в tx2 —
  строки не было в контексте) и ровно один UPDATE (состояние
  изменилось); в БД имя обновилось.
- Стартовый код (добавить в `MergeService`):

```java
    /**
     * Тема 30, задание 02: tx1 — em.find (detached); p.setName;
     * tx2 — m = em.merge(p), до commit зафиксировать
     * em.contains(m); commit.
     * Вернуть Object[]{m != p, copyIsManaged, m.getId()}.
     */
    public Object[] mergeReturnsManagedCopy(Long productId, String newName) {
        // TODO: тема 30, задание 02
        throw new UnsupportedOperationException("TASK-02");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t30.TASK02Test#mergeReturnsManagedCopyDifferentFromOriginal
```

- Критерий приёмки:
  - тест зелёный;
  - возвращённая сущность НЕ тот инстанс, что передали в `em.merge`;
  - `em.contains` для результата merge — true (до commit);
  - в SQL два SELECT по таблице `products` (загрузка в tx1 + загрузка
    merge) и ровно 1 UPDATE;
  - в БД имя обновилось.
- Подсказка (не решение):
  merge никогда не «оживляет» переданный объект: он копирует его
  состояние в управляемый инстанс (при необходимости загрузив строку)
  и возвращает этот инстанс.
