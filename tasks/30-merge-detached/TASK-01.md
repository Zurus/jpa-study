# Задание 01. Detached Product: изменение поля без merge не сохраняется

- Тема: merge() и detached entity
- Difficulty: 1/10
- Что нужно сделать:
  1. Создайте в `src/main/java/com/example/jpalab/service/` сервис
     `MergeService` (имя бина — `mergeService`) со стартовым кодом из
     задания ниже.
  2. Реализуйте метод `detachedChangeIsNotSavedWithoutMerge`:
     - tx1: `Product p = em.find(Product.class, productId)`; commit —
       после транзакции инстанс **detached**;
     - вне контекста: `p.setName(newName)` — без merge, без save,
       без persist;
     - tx2 (новая сессия): `boolean tracked = em.contains(p)`;
     - верните `Object[]{p.getName(), tracked}` — имя в памяти и то,
       отслеживает ли инстанс новая сессия.
  Тест сеет один товар, перехватывает SQL вокруг вызова и проверяет:
  имя в памяти изменилось (сеттер сработал), новая сессия инстанс НЕ
  отслеживает (`em.contains` == false), в перехваченном SQL — ровно
  ОДИН SELECT по таблице `products` (загрузка в tx1) и ни одного
  INSERT/UPDATE/DELETE, в БД имя не изменилось.
- Стартовый код:

```java
package com.example.jpalab.service;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Map;

@Service("mergeService")
public class MergeService {

    @PersistenceContext
    private EntityManager em;

    @Autowired
    private ProductRepository productRepository;

    private final TransactionTemplate tx;

    public MergeService(PlatformTransactionManager transactionManager) {
        this.tx = new TransactionTemplate(transactionManager);
    }

    /**
     * Тема 30, задание 01: tx1 — em.find (после commit инстанс
     * detached); p.setName(newName) БЕЗ merge; tx2 — em.contains(p);
     * вернуть Object[]{p.getName(), tracked}.
     */
    public Object[] detachedChangeIsNotSavedWithoutMerge(Long productId, String newName) {
        // TODO: тема 30, задание 01
        throw new UnsupportedOperationException("TASK-01");
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t30.TASK01Test#detachedFieldChangeIsNotSavedWithoutMerge
```

- Критерий приёмки:
  - тест зелёный;
  - `em.contains` для инстанса в новой сессии — false;
  - в перехваченном SQL ровно один SELECT, ни одного INSERT/UPDATE/DELETE;
  - имя товара в БД не изменилось.
- Подсказка (не решение):
  detached-инстанс «вне игры» для любой сессии: в её persistence
  context у него нет снапшота, и сравнивать изменения не с чем —
  Hibernate о нём просто ничего не знает.
