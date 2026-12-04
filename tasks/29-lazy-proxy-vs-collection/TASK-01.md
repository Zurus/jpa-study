# Задание 01. Загрузка Product: LAZY-категория не загружается

- Тема: LAZY proxy vs LAZY collection
- Difficulty: 1/10
- Что нужно сделать:
  1. Создайте в `src/main/java/com/example/jpalab/service/` сервис
     `LazyLoadingService` (имя бина — `lazyLoadingService`)
     со стартовым кодом из задания ниже.
  2. Реализуйте метод `loadProductWithLazyCategory`: в одной
     транзакции (`TransactionTemplate`) загрузите товар
     `em.find(Product.class, productId)` — и НИЧЕГО не делайте с
     `category` (ни сеттера, ни обращения к свойствам категории);
     commit. Возвращайте сущность.
  Тест создаёт категорию с одним товаром, перехватывает SQL вокруг
  вызова и проверяет: ровно ОДИН SELECT по таблице `products`
  (общее число выражений — 1), ни одного SELECT по таблице
  `categories` — `@ManyToOne(fetch = LAZY)` загружает не строку
  категории, а LAZY-прокси, построенный по внешнему ключу;
  возвращённый товар не пуст, и `product.getCategory()` —
  неинициализированный прокси Hibernate
  (`org.hibernate.proxy.HibernateProxy`,
  `getHibernateLazyInitializer().isUninitialized()` == true).
- Стартовый код:

```java
package com.example.jpalab.service;

import com.example.jpalab.entity.Product;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service("lazyLoadingService")
public class LazyLoadingService {

    @PersistenceContext
    private EntityManager em;

    private final TransactionTemplate tx;

    public LazyLoadingService(PlatformTransactionManager transactionManager) {
        this.tx = new TransactionTemplate(transactionManager);
    }

    /**
     * Тема 29, задание 01: одна транзакция — em.find(productId);
     * к category НЕ обращаться; commit; вернуть сущность.
     */
    public Product loadProductWithLazyCategory(Long productId) {
        // TODO: тема 29, задание 01
        throw new UnsupportedOperationException("TASK-01");
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t29.TASK01Test#loadingProductDoesNotLoadCategory
```

- Критерий приёмки:
  - тест зелёный;
  - в перехваченном SQL ровно один SELECT по таблице `products`
    и ни одного SELECT по таблице `categories`;
  - `product.getCategory()` — неинициализированный прокси.
- Подсказка (не решение):
  при `@ManyToOne(fetch = LAZY)` Hibernate в момент загрузки
  «многих» строку «одного» не читает — он создаёт прокси, которому
  для существования нужен только идентификатор из внешнего ключа.
