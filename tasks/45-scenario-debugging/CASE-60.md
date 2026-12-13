# Кейс 60. Batch update с Auditing

- Тема: Batch update с Auditing (тема 44)
- Difficulty: 10/10
- Сценарий: пакетное обновление цен по категории. Контракт: при
  смене цен у каждой изменённой строки должен обновляться и
  аудиторский штамп `updated_at` (Auditing, @EnableJpaAuditing):
  «когда цену поменяли» видно по каждой строке. Сейчас обновление
  выполнено bulk-UPDATE (JPQL), который не проходит через
  JPA-сущности: слушатели auditing не срабатывают, `updated_at`
  всех изменённых строк остаётся устаревшим (время вставки), а
  цены меняются — аудит врёт.
- Что нужно сделать: обнови цены так, чтобы каждая изменённая
  строка получила актуальный `updated_at` (auditing зафиксировал
  реальное изменение). Число обновлённых строк верни как раньше.
  Тест менять нельзя.
- Дефектный стартовый код:
  - `src/main/java/com/example/jpalab/service/ScenarioBulkPriceService.java`
  - инфраструктура: `src/main/java/com/example/jpalab/repository/ScenarioBulkPriceRepository.java`
    (есть выборка `findByCategoryName` — используй её)

  ```java
  @Transactional
  public int updatePricesByCategory(String categoryName, BigDecimal newPrice) {
      // Баг: bulk-UPDATE (JPQL) не проходит через JPA-сущности:
      // слушатели auditing не срабатывают, updated_at всех
      // изменённых строк остаётся устаревшим (время вставки).
      return repository.bulkSetPrice(categoryName, newPrice);
  }
  ```
- Тест для проверки:
  ```bash
  mvn -Dtest=com.example.jpalab.tasks.t45.CASE60Test#categoryPriceUpdateRefreshesAuditingTimestamp
  ```
- Критерий приёмки:
  - тест зелёный;
  - обновлено все строки категории (метод возвращает 3);
  - цена каждой строки обновлена (99.00);
  - `updated_at` каждой изменённой строки позже значения «до»
    обновления.
- Подсказка (не решение): bulk-UPDATE — это «сырой» SQL для JPA
  (см. тему 33): ни persistence context, ни слушатели, ни
  auditing не знают о нём. Auditing обновляет `updated_at`
  только на «живых» сущностях, прошедших через EntityManager:
  загрузи сущности, измени цену на каждой, дай JPA их
  сохранить. Цена вопроса — число UPDATE-запросов: для
  пакетных операций это осознанный компромисс «аудит vs
  скорость».
