# Кейс 59. Transactional outbox с повторной доставкой

- Тема: Transactional outbox с повторной доставкой (тема 42)
- Difficulty: 9/10
- Сценарий: доставка outbox-событий — at-least-once: запись может
  быть доставлена ДВАЖДЫ (подтверждение потеряно, поллингер
  перезапустили, кэша нет). Побочный эффект доставки — запись в
  журнал `operation_logs` — обязан применяться ровно ОДИН раз:
  повторная доставка уже доставленного события (статус PROCESSED)
  — no-op (вернуть false), а «свежее» событие доставляется как
  обычно (true, статус PROCESSED, штамп `processed_at`). Сейчас
  статус записи не проверяется: повторная доставка применяет
  побочный эффект повторно (дубль строки в журнале) и возвращает
  true.
- Что нужно сделать: сделай доставку идемпотентной: событие с
  статусом PROCESSED не должно повторять побочный эффект. Тест
  менять нельзя.
- Дефектный стартовый код:
  - `src/main/java/com/example/jpalab/service/ScenarioOutboxDeliveryService.java`

  ```java
  @Transactional
  public boolean deliver(String eventId) {
      OutboxEvent event = outboxEventRepository.findByEventId(eventId)
              .orElseThrow(() -> new IllegalStateException("нет события: " + eventId));
      // Баг: статус записи не проверяется — повторная доставка
      // уже доставленного события применяет побочный эффект
      // повторно (дубль строки в журнале).
      operationLogRepository.save(new OperationLog(
              event.getAggregateId(), "DELIVERED:" + event.getType(), 1));
      event.setStatus("PROCESSED");
      event.setProcessedAt(LocalDateTime.now());
      outboxEventRepository.save(event);
      return true;
  }
  ```
- Тест для проверки:
  ```bash
  mvn -Dtest=com.example.jpalab.tasks.t45.CASE59Test#redeliveryDoesNotDoubleApplyEffect
  ```
- Критерий приёмки:
  - тест зелёный;
  - первая доставка возвращает true, побочный эффект применён
    (строка в журнале), запись помечена PROCESSED со штампом
    `processed_at`;
  - повторная доставка того же события возвращает false и НЕ
    добавляет строку в журнал;
  - другое (свежее) событие доставляется как обычно.
- Подсказка (не решение): гарантия at-least-once обязывает
  получателя дедуплицировать (см. тему 42, задания 04–05). В нашем
  outbox статус записи — это маркер «уже доставлено»: проверь его
  ДО применения побочного эффекта. «Сначала эффект, потом статус»
  без проверки — двойное применение.
