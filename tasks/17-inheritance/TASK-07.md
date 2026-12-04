# Задание 07. JOINED: иерархия Vehicle / Car / Bus

- Тема: Наследование сущностей (Entity Inheritance)
- Difficulty: 7/10
- Что нужно сделать:
Создать отдельную иерархию со стратегией `JOINED`
(пакет `com.example.jpalab.entity.vehicle`):

- `Vehicle` — корень-`@Entity`: `id` (IDENTITY),
  `createdAt: LocalDateTime`; `@Table(name = "vehicles")`,
  `@Inheritance(strategy = InheritanceType.JOINED)`,
  `@DiscriminatorColumn(name = "vtype")`;
- `Car extends Vehicle` — `seats: Integer`,
  `@Table(name = "cars")`;
- `Bus extends Vehicle` — `capacity: Integer`,
  `@Table(name = "buses")`.

Только `lombok`-геттеры/сеттеры и конструктор по умолчанию.
Методы сервиса не требуются.
- Стартовый код:
```java
// TODO: создать классы Vehicle, Car, Bus в пакете com.example.jpalab.entity.vehicle
// (поля, таблицы, стратегии — см. «Что нужно сделать»)
```
- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t17.TASK07Test#joinedHierarchyBaseTablePlusSubclassTables
```

- Критерий приёмки:

- `persist(Car)` создаёт строку и в `vehicles`, и в `cars`
  (связь по общему `id`), `vtype` заполнен;
- persist одного объекта — ровно **2** prepared statement
  (корень + подкласс);
- полиморфный запрос по `Vehicle` видит оба подкласса;
- `em.find(Vehicle.class, id)` возвращает `Car`.

- Подсказка (не решение):

При JOINED запись разбивается по уровням иерархии — именно
количество prepared statement отличает её от SINGLE_TABLE.
Чтение через join выполняется одним запросом.
