# Задание 01. Soft-deleted User остаётся в БД

- Тема: Soft delete и уникальные ограничения
- Difficulty: 1/10
- Что нужно сделать:
  1. В `src/main/java/com/example/jpalab/service/SoftDeleteUniqueService.java`
     создайте сервис (имя бина — `softDeleteUniqueService`) по
     стартовому коду ниже.
  2. Добавьте метод задания: логически удалить АКТИВНОГО пользователя
     с указанным email (установить `deleted = true` — UPDATE'ом,
     например через загрузку + изменение + сохранение или
     JPQL-UPDATE) и вернуть число помеченных строк (1 — найден и
     помечен, 0 — активного пользователя с таким email нет).
- Стартовый код:

```java
package com.example.jpalab.service;

import com.example.jpalab.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Map;

@Service("softDeleteUniqueService")
public class SoftDeleteUniqueService {

    @PersistenceContext
    private EntityManager em;

    private final UserRepository userRepository;
    private final TransactionTemplate tx;

    public SoftDeleteUniqueService(UserRepository userRepository,
                                   PlatformTransactionManager transactionManager) {
        this.userRepository = userRepository;
        this.tx = new TransactionTemplate(transactionManager);
    }

    /**
     * Логически удаляет активного пользователя с указанным email.
     * Физический DELETE не выполняется — строка остаётся в таблице
     * users с deleted = true. Возврат: число помеченных строк
     * (1 или 0).
     */
    public int softDeleteByEmail(String email) {
        // TODO: в транзакции найти активного (deleted = false)
        //       пользователя с таким email, пометить deleted = true;
        //       commit; вернуть 1/0
        throw new UnsupportedOperationException("TASK-01");
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t38.TASK01Test#softDeleteKeepsRowInDatabase
```

- Критерий приёмки:
  - тест зелёный;
  - метод возвращает 1; в перехваченном SQL есть UPDATE по `users`
    и НЕТ `DELETE FROM users`;
  - физическая строка пользователя в таблице `users` существует,
    `deleted = true`.
- Подсказка (не решение):
  - `em.remove` здесь НЕ подходит — без `@SQLDelete` он выполнит
    физический DELETE;
  - активным считается пользователь с `deleted = false` — фильтр по
    флагу делаете вы сами (на сущности нет `@Where`).
