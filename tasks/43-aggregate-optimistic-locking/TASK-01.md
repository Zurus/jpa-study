# Задание 01. @Version на Order

- Тема: Optimistic locking для агрегата
- Difficulty: 1/10
- Что нужно сделать:
  1. Создайте в `src/main/java` сервис
     `com.example.jpalab.service.OrderVersionService` (бин
     `orderVersionService`; конструктор: `OrderRepository`,
     `OrderItemRepository`, `ProductRepository`,
     `PlatformTransactionManager` — из него создайте
     `TransactionTemplate`) и добавьте метод
     `Map<String, Object> orderVersionReport(Long orderId, String newStatus)`
     — обновление корня агрегата в одной транзакции с фиксацией
     версионного номера ДО и ПОСЛЕ:
     - в одной транзакции: `orderRepository.findById(orderId)`,
       запомнить `version` (до), `setStatus(OrderStatus.valueOf(newStatus))`,
       `orderRepository.save(order)` → COMMIT;
     - после коммита перечитать `version` строки `orders` (новое
       чтение) и собрать отчёт.
     - отчёт:
       - `versionBefore` (Long) — версия корня до обновления (0);
       - `versionAfter` (Long) — версия корня после коммита (1);
       - `incremented` (Boolean) — версия выросла ровно на 1 (true);
       - `statusChanged` (Boolean) — статус в БД стал newStatus (true).
  2. В этом файле объявите (можно с `throw new
     UnsupportedOperationException("TASK-XX")`) и остальные методы
     сервиса — они дописываются в заданиях 02–10 (список — в README).
- Важно: `@Version` у `Order` уже есть в стартовом коде (колонка
  `orders.version`); ваше действие — только бизнес-обновление в
  транзакции, механику версии не трогать.
- Тест создаёт товар и заказ (статус NEW, один элемент, версия 0),
  вызывает `orderVersionReport(orderId, "CONFIRMED")` и проверяет
  отчёт (0 → 1, incremented, statusChanged) и состояние БД:
  `status` = CONFIRMED, `version` = 1.
- Стартовый код (создать `src/main/java/com/example/jpalab/service/OrderVersionService.java`):

```java
package com.example.jpalab.service;

import com.example.jpalab.dto.OrderItemDto;
import com.example.jpalab.repository.OrderItemRepository;
import com.example.jpalab.repository.OrderRepository;
import com.example.jpalab.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service("orderVersionService")
public class OrderVersionService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final TransactionTemplate tx;

    public OrderVersionService(OrderRepository orderRepository,
                               OrderItemRepository orderItemRepository,
                               ProductRepository productRepository,
                               PlatformTransactionManager transactionManager) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.productRepository = productRepository;
        this.tx = new TransactionTemplate(transactionManager);
    }

    /** Тема 43, задание 01: версия корня агрегата. */
    public Map<String, Object> orderVersionReport(Long orderId, String newStatus) {
        // TODO: одна транзакция — findById, versionBefore,
        //       setStatus, save; после коммита — перечитать version,
        //       вернуть отчёт (versionBefore/versionAfter/incremented/statusChanged).
        throw new UnsupportedOperationException("TASK-01");
    }

    /** Тема 43, задание 02. */
    public Map<String, Object> itemVersionReport(Long itemId, int newQuantity) {
        throw new UnsupportedOperationException("TASK-02");
    }

    /** Тема 43, задание 03. */
    public Map<String, Object> orderUpdateConflictReport(Long orderId,
                                                         String winnerStatus,
                                                         String staleStatus) {
        throw new UnsupportedOperationException("TASK-03");
    }

    /** Тема 43, задание 04. */
    public Map<String, Object> itemUpdateConflictReport(Long itemId,
                                                        int winnerQty,
                                                        int staleQty) {
        throw new UnsupportedOperationException("TASK-04");
    }

    /** Тема 43, задание 05. */
    public Map<String, Object> addItemConflictReport(Long orderId, Long productId,
                                                     int quantity, String price,
                                                     String winnerStatus) {
        throw new UnsupportedOperationException("TASK-05");
    }

    /** Тема 43, задание 06. */
    public Map<String, Object> removeItemConflictReport(Long orderId, String winnerStatus) {
        throw new UnsupportedOperationException("TASK-06");
    }

    /** Тема 43, задание 07. */
    public Map<String, Object> totalAmountConflictReport(Long orderId,
                                                         String winnerTotal,
                                                         String staleTotal) {
        throw new UnsupportedOperationException("TASK-07");
    }

    /** Тема 43, задание 08. */
    public Map<String, Object> atomicityReport(Long orderId, Long productId,
                                               int quantity, String price,
                                               String winnerStatus,
                                               String staleTotal) {
        throw new UnsupportedOperationException("TASK-08");
    }

    /** Тема 43, задание 09. */
    public Map<String, Object> concurrentSyncReport(Long orderId,
                                                    List<OrderItemDto> syncA,
                                                    List<OrderItemDto> syncB) {
        throw new UnsupportedOperationException("TASK-09");
    }

    /** Тема 43, задание 10. */
    public Map<String, Object> versionScopeTrapReport(Long orderId, Long itemId,
                                                      int newQuantity,
                                                      String newStatus) {
        throw new UnsupportedOperationException("TASK-10");
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t43.TASK01Test#orderVersionIncrementsOnStatusUpdate
```
