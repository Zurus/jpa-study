# Кейс 42. Transactional outbox без транзакции

- Тема: Transactional outbox (тема 42)
- Difficulty: 2/10
- Сценарий: операция «создать заказ + записать событие
  ORDER_CREATED в outbox-журнал» выполняется одной внешней
  транзакцией. Если после записи события проверка остатка не
  проходит, внешняя транзакция откатывается — и событие ОБЯЗАНО
  откатиться вместе с ней: «сиротское» событие, коммитнутое без
  своего заказа, недопустимо. Сейчас запись события уходит в
  отдельную вложенную транзакцию, которая коммитится сразу — до
  того, как внешняя операция завершилась: в журнале остаётся
  событие без заказа.
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/service/ScenarioOutboxEventWriter.java`
  и/или `src/main/java/com/example/jpalab/service/
  ScenarioOutboxService.java`) и исправь его, чтобы событие
  откатывалось вместе с заказом. Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/example/jpalab/service/ScenarioOutboxEventWriter.java`):

```java
@Transactional(propagation = Propagation.REQUIRES_NEW)
public void publishOrderCreated(String eventId, Long orderId, String payload) {
    outboxEventRepository.save(new OutboxEvent(
            eventId, "ORDER_CREATED", orderId, payload, "PENDING"));
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE42Test#eventDoesNotSurviveRolledBackOrder
```

- Критерий приёмки:
  - тест зелёный;
  - откатившаяся операция не оставляет ни заказа, ни события
    (native-SELECT: в `outbox_events` нет события с этим
    `event_id`);
  - успешная операция продолжает создавать заказ и событие
    вместе.
- Подсказка (не решение): у вложенного вызова есть свой
  «режим» подключения к транзакции — посмотри, какой режим
  делает запись события частью ВНЕШНЕЙ транзакции, а не своей
  отдельной.
