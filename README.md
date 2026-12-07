# jpa-lab

Лабораторная работа: Spring Boot 3.2 + Spring Data JPA + Hibernate (H2, in-memory).
Практическая часть курса JavaRush «SQL & Hibernate»: Spring Data JPA / Hibernate.

## Что внутри

- Сущности: `Product` (с `@Version`, Auditing, Bean Validation), `Category`, `Order`.
- Репозитории, сервисы, DTO.
- 37 тем и 370 заданий — каждое задание проверяется заранее созданным unit-тестом (10 заданий и 10 тестов на тему, difficulty 1–10 внутри темы).
- Документация: `PROJECT_SPEC.md` (спецификация), `PROGRESS.md` (ход работы).

## Темы

| Тема | Задания | Тесты | Difficulty |
|---|---:|---:|---|
| 01. Derived queries | 10 | 10 | 1–10 |
| 02. @Query JPQL | 10 | 10 | 1–10 |
| 03. @Query native SQL | 10 | 10 | 1–10 |
| 04. GROUP BY / HAVING | 10 | 10 | 1–10 |
| 05. @ManyToOne + @JoinColumn | 10 | 10 | 1–10 |
| 06. @OneToMany + mappedBy | 10 | 10 | 1–10 |
| 07. N+1 | 10 | 10 | 1–10 |
| 08. Пагинация | 10 | 10 | 1–10 |
| 09. @Modifying | 10 | 10 | 1–10 |
| 10. Проекции | 10 | 10 | 1–10 |
| 11. Жизненный цикл Entity | 10 | 10 | 1–10 |
| 12. Нюансы | 10 | 10 | 1–10 |
| 13. Specification | 10 | 10 | 1–10 |
| 14. Criteria API | 10 | 10 | 1–10 |
| 15. @ElementCollection | 10 | 10 | 1–10 |
| 16. @ManyToMany | 10 | 10 | 1–10 |
| 17. Entity Inheritance | 10 | 10 | 1–10 |
| 18. Embedded-типы и конвертеры | 10 | 10 | 1–10 |
| 19. `@Transactional`: propagation и rollback | 10 | 10 | 1–10 |
| 20. Пессимистичная блокировка | 10 | 10 | 1–10 |
| 21. First-level cache | 10 | 10 | 1–10 |
| 22. Second-level cache | 10 | 10 | 1–10 |
| 23. N+1: обнаружение и решения | 10 | 10 | 1–10 |
| 24. Collections: LAZY, initialization and modification | 10 | 10 | 1–10 |
| 25. Flush и ActionQueue | 10 | 10 | 1–10 |
| 26. JDBC batching и saveAll() | 10 | 10 | 1–10 |
| 27. Soft delete | 10 | 10 | 1–10 |
| 28. Dirty checking и snapshot | 10 | 10 | 1–10 |
| 29. LAZY proxy vs LAZY collection | 10 | 10 | 1–10 |
| 30. merge() и detached entity | 10 | 10 | 1–10 |
| 31. orphanRemoval vs cascade = REMOVE | 10 | 10 | 1–10 |
| 32. `@Transactional`: self-invocation | 10 | 10 | 1–10 |
| 33. Bulk operations и persistence context | 10 | 10 | 1–10 |
| 34. Custom repository implementations (опционально) | 10 | 10 | 1–10 |
| 35. Keyset pagination (опционально) | 10 | 10 | 1–10 |
| 36. Collection synchronization from DTO | 10 | 10 | 1–10 |
| 37. Aggregate consistency: Order и OrderItems | 10 | 10 | 1–10 |

## Как проходить задания

1. Открой `TASK-XX.md` (в папке `tasks/<тема>/`; общий контекст темы — в `README.md` этой папки).
2. Реализуй задание в `src/main/java`.
3. Запусти указанный в задании тест:
   `mvn -Dtest=<полное имя тестового класса>#<имя метода>`
4. Тест должен пройти.

## Решения

Решения в виде markdown-файлов не создаются.
Каждое задание проверяется готовым unit-тестом.

## Следующие шаги

Все 37 тем созданы (370 заданий, 370 тестов); создание контента курса завершено.
Дальше — реализация заданий: начинайте с темы 01 (или продолжайте с текущей темы
по `PROGRESS.md`), прогоняя по одному тесту на задание;
`mvn test` целиком — для общего счёта.
Финальный аудит после добавления темы 37: дублей между 37 темами нет, раскрытых
решений в `tasks/` нет (полные SQL-шаблоны из starter-комментариев темы 03 убраны),
папки `answers/` нет.
