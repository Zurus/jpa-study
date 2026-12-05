# Задание 01. @Transactional на public-методе: транзакция создаётся

- Тема: @Transactional: self-invocation
- Difficulty: 1/10
- Что нужно сделать:
  1. Создайте в `src/main/java/com/example/jpalab/service/` сервис
     `SelfInvocationService` по стартовому коду ниже (имя бина —
     строго `selfInvocationService`).
  2. Реализуйте метод `beginAndCommit(name)`:
     - `@Transactional` (стандартная аннотация, без атрибутов);
     - зафиксируйте внутри метода значения
       `TransactionSynchronizationManager.isActualTransactionActive()`
       и `TransactionSynchronizationManager.isSynchronizationActive()`;
     - `em.persist` новой `Category` с именем `name`, `em.flush`.
     - Верните `Object[]{txActive, syncActive, categoryId}`
       (Boolean, Boolean, Long).
  Тест (НЕ транзакционный) проверяет: до вызова в потоке теста
  транзакции нет; отчёт метода — `[true, true, id != null]`; в
  перехваченном SQL ровно один `insert into categories`; после возврата
  вызова транзакции в потоке теста снова нет (прокси закрыл её
  commit'ом); в БД строка категории есть.
- Стартовый код:

```java
package com.example.jpalab.service;

import com.example.jpalab.entity.Category;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class SelfInvocationService {

    @PersistenceContext
    private EntityManager em;

    /**
     * Самовнедрённый прокси: через него @Transactional-методы этого
     * же класса вызываются с применением аннотации (задания 03, 05,
     * 06, 10).
     */
    @Autowired
    @Lazy
    private SelfInvocationService self;

    /**
     * Тема 32, задание 01: @Transactional public-метод, вызванный
     * снаружи (через прокси): внутри — активная транзакция; persist +
     * flush категории; вернуть [txActive, syncActive, categoryId].
     */
    @Transactional
    public Object[] beginAndCommit(String name) {
        // TODO: тема 32, задание 01
        throw new UnsupportedOperationException("TASK-01");
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t32.TASK01Test#publicTransactionalMethodCreatesTransaction
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт `[true, true, id]` с `id != null`;
  - ровно один `insert into categories` в перехваченном SQL;
  - до и после вызова в потоке теста транзакции нет, после вызова
    строка в БД есть.
- Подсказка (не решение):
  тест вызывает метод у бина из контекста Spring — то есть через
  прокси; именно прокси открывает транзакцию до выполнения тела и
  закрывает её commit'ом после возврата.
