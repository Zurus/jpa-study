# Задание 01. Два dirty-поля — один UPDATE

- Тема: Dirty checking и snapshot
- Difficulty: 1/10
- Что нужно сделать:
  1. Создайте в `src/main/java/com/example/jpalab/service/` сервис
     `DirtyCheckingService` (имя бина — `dirtyCheckingService`)
     со стартовым кодом из задания ниже.
  2. Реализуйте метод `changeTwoFields`: в одной транзакции
     (`TransactionTemplate`) загрузите товар
     `em.find(Product.class, productId)`, измените `price` и
     `stockQuantity` сеттерами — БЕЗ `repository.save()`, commit.
     Возвращайте `Object[] {price, stockQuantity}` — значения полей
     в памяти у managed-инстанции после commit.
  Тест создаёт товар (цена 10.00, остаток 5), перехватывает SQL
  вокруг вызова и проверяет: ровно ОДИН UPDATE по таблице
  `products` (snapshot сравнивается с текущим состоянием на
  сущность, а не на поле — два изменённых поля дают один
  `EntityUpdateAction`), ни одного INSERT/DELETE, и что обе новые
  значения зафиксированы в БД (native-SELECT).
- Стартовый код:

```java
package com.example.jpalab.service;

import com.example.jpalab.entity.Product;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;

@Service("dirtyCheckingService")
public class DirtyCheckingService {

    @PersistenceContext
    private EntityManager em;

    private final TransactionTemplate tx;

    public DirtyCheckingService(PlatformTransactionManager transactionManager) {
        this.tx = new TransactionTemplate(transactionManager);
    }

    /**
     * Тема 28, задание 01: одна транзакция — em.find(productId),
     * сеттеры price и stockQuantity (БЕЗ save), commit; возврат
     * {price, stockQuantity} из памяти.
     */
    public Object[] changeTwoFields(Long productId, BigDecimal newPrice, int newStock) {
        // TODO: тема 28, задание 01
        throw new UnsupportedOperationException("TASK-01");
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t28.TASK01Test#twoDirtyFieldsProduceSingleUpdate
```

- Критерий приёмки:
  - тест зелёный;
  - в перехваченном SQL ровно один UPDATE `products`, INSERT и
    DELETE отсутствуют;
  - в БД новая цена И новый остаток (обе строки обновлены одним
    UPDATE).
- Подсказка (не решение):
  snapshot — снимок состояния в момент загрузки, и при flush для
  каждой managed-сущности делается одно сравнение «текущее vs
  snapshot», сколько бы сеттеров вы ни вызвали.
