# Кейс 21. REQUIRES_NEW внутри того же класса

- Тема: @Transactional: распространение REQUIRES_NEW (тема 19)
- Difficulty: 1/10
- Сценарий: `ScenarioAuditService.adjustStockAndAudit` меняет остаток
  товара и пишет строку аудита. Основная операция может упасть
  (валидация, внешний сервис) — её изменения откатятся, а строка
  аудита описывает «что пытались сделать» и должна СОХРАНИТЬСЯ: она
  пишется в отдельной транзакции с распространением `REQUIRES_NEW`
  (свой commit). Сейчас при сбое строка аудита теряется вместе с
  откатом: вызов `writeAudit` идёт напрямую внутри класса, и отдельная
  транзакция не возникает.
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/service/ScenarioAuditService.java`)
  и исправь его, чтобы строка аудита фиксировалась независимо от
  судьбы основной операции. Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/example/jpalab/service/ScenarioAuditService.java`):

```java
@Transactional
public void adjustStockAndAudit(Long productId, int delta, boolean failMainOperation) {
    Product product = em.find(Product.class, productId);
    product.setStockQuantity(product.getStockQuantity() + delta);

    // Строка аудита — в отдельной транзакции, чтобы пережить откат основной операции.
    writeAudit(product.getName(), delta);

    if (failMainOperation) {
        throw new IllegalStateException("main operation failed (simulated)");
    }
}

@Transactional(propagation = Propagation.REQUIRES_NEW)
public void writeAudit(String subject, int delta) {
    em.persist(new Case21AuditLog(subject, delta));
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE21Test#auditRowSurvivesMainOperationRollback
```

- Критерий приёмки:
  - тест зелёный;
  - основная операция упала, и её откат восстановил остаток (10);
  - ровно одна строка аудита в `case21_audit_log` — закоммичена в
    отдельной транзакции и пережила откат основной операции.
- Подсказка (не решение): транзакционные границы Spring открывает
  прокси — проверь, доходит ли вызов `REQUIRES_NEW`-метода из класса
  самого себя до прокси.
