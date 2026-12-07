# Задание 01. Добавление нового элемента

- Тема: Collection synchronization from DTO
- Difficulty: 1/10
- Что нужно сделать:
  1. Создайте в `src/main/java/com/example/jpalab/service/` сервис
     `ProductItemsSyncService` по стартовому коду ниже (бин
     `productItemsSyncService`).
  2. Реализуйте метод
     `ProductItemsSyncResult synchronizeItems(Long productId, List<ProductItemDto> incomingItems)`
     в транзакции: загрузите управляемый `Product` по `productId` и
     обработайте входную коллекцию. В этом задании — первый случай
     семантики: **DTO без id** означает новый элемент — создайте
     `ProductItem` с именем из DTO, установите обратную ссылку
     `item.setProduct(product)` и добавьте элемент в коллекцию
     управляемого продукта. Существующие элементы не трогайте
     (не удаляйте, не пересоздавайте). Возвратите
     `ProductItemsSyncResult` со счётчиками (created — сколько
     создано, остальные — 0 в этом сценарии).
  Тест создаёт товар с одним элементом `A`, вызывает
  `synchronizeItems` со списком из одного DTO без id (`B`) и
  проверяет: created == 1; в БД оба элемента; строка `A` не
  пересоздана (id тот же); deleted == 0.
- Стартовый код:

```java
package com.example.jpalab.service;

import com.example.jpalab.dto.ProductItemDto;
import com.example.jpalab.dto.ProductItemsSyncResult;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductItemsSyncService {

    // TODO: инъекции — EntityManager (@PersistenceContext) и/или
    //       репозитории, TransactionTemplate на
    //       PlatformTransactionManager (паттерн — сервисы тем 30/31).

    /**
     * Тема 36, задание 01: синхронизация коллекции Product.items с
     * входящим списком DTO. Задание 01 — только первый случай:
     * DTO без id → новый ProductItem (обратная ссылка + добавление
     * в управляемую коллекцию). Полная семантика — README темы 36.
     */
    public ProductItemsSyncResult synchronizeItems(Long productId, List<ProductItemDto> incomingItems) {
        // TODO: тема 36, задание 01
        throw new UnsupportedOperationException("TASK-01");
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t36.TASK01Test#addsNewItem
```

- Критерий приёмки:
  - тест зелёный;
  - created == 1, updated == 0, deleted == 0, ignored == 0;
  - в БД элементы `A` и `B`; id строки `A` не изменился.
- Подсказка (не решение):
  новый элемент сохраняется сам — cascade маппинга и обратная
  ссылка делают за вас persist; главное — добавить его в
  коллекцию УПРАВЛЯЕМОГО продукта внутри транзакции.
