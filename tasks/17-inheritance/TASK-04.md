# Задание 04. @DiscriminatorValue: явные значения дискриминатора

- Тема: Наследование сущностей (Entity Inheritance)
- Difficulty: 4/10
- Что нужно сделать:
Зафиксировать значения колонки-дискриминатора `ptype`:

- `DigitalProduct` — `"DIGITAL"`;
- `PhysicalProduct` — `"PHYSICAL"`.

Артефакт — аннотации `@DiscriminatorValue` на подклассах
(настройка из TASK-03 сохраняется).
- Стартовый код:
```java
// существующие сущности BaseEntity / DigitalProduct / PhysicalProduct —
// на подклассах добавляются @DiscriminatorValue (см. «Что нужно сделать»)
```
- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t17.TASK04Test#explicitDiscriminatorValuesInColumn
```

- Критерий приёмки:

- в `products_base` у строки цифрового товара `ptype = 'DIGITAL'`;
- у строки физического товара `ptype = 'PHYSICAL'`.

- Подсказка (не решение):

Без `@DiscriminatorValue` Hibernate 6 пишет в колонку имя класса
(`DigitalProduct`/`PhysicalProduct`) — тест сравнивает точное
значение, поэтому неявный дискриминатор не пройдёт.
