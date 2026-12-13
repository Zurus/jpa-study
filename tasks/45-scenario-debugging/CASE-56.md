# Кейс 56. Optimistic retry по нескольким Product

- Тема: Optimistic retry с несколькими Product (тема 39)
- Difficulty: 6/10
- Сценарий: пакетная ценовая ревизия умножает цену ВСЕХ товаров из
  списка на один и тот же фактор. Расчёт ревизии медленный (в
  методе есть пауза «расчёта»): пока он идёт, «параллельный»
  процесс закоммитит своё изменение цены по одному из товаров
  (100.00 → 105.00). Оптимистичный конфликт обязан приводить к
  повтору попытки ПОВЕРХ СВЕЖЕГО состояния товаров: фактор
  применяется ровно один раз, поверх последнего значения. Итог:
  A = 100.00 × 1.10 = 110.00, B = 105.00 × 1.10 = 115.50.
  Сейчас копии товаров загружаются один раз — до расчёта и до
  цикла повторов: повтор множит фактор повторно по устаревшим
  копиям, а их устаревшая версия никогда не совпадает с БД —
  ревизия завершается «retry exhausted».
- Что нужно сделать: перестрой retry так, чтобы каждая попытка
  читала товары в их свежем состоянии и применяла фактор один
  раз (все товары — одной атомарной операцией). Паузу «медленного
  расчёта» сохрани — она часть сценария. Тест менять нельзя.
- Дефектный стартовый код:
  - `src/main/java/com/example/jpalab/service/ScenarioMultiProductRetryService.java`
  - инфраструктура: `src/main/java/com/example/jpalab/repository/ScenarioMultiProductRetryRepository.java`

  ```java
  public void applyPriceRevision(List<String> names, BigDecimal factor) {
      // Баг: копии загружаются ОДИН раз — до «расчёта» и до
      // цикла повторов: при конфликте повтор множит фактор
      // повторно по устаревшим копиям, а их устаревшая версия
      // никогда не совпадает с БД.
      List<Product> copies = names.stream()
              .map(n -> repository.findByName(n).orElseThrow(...))
              .toList();

      try {
          Thread.sleep(300); // «медленный расчёт» — часть сценария
      } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
      }

      for (int attempt = 0; ; attempt++) {
          if (attempt >= MAX_ATTEMPTS) {
              throw new IllegalStateException(
                      "retry exhausted: версионный конфликт не разрешён");
          }
          int conflicts = 0;
          for (Product product : copies) {
              product.setPrice(product.getPrice().multiply(factor));
              try {
                  repository.save(product);
              } catch (ObjectOptimisticLockingFailureException e) {
                  conflicts++;
              }
          }
          if (conflicts == 0) {
              return;
          }
      }
  }
  ```
- Тест для проверки:
  ```bash
  mvn -Dtest=com.example.jpalab.tasks.t45.CASE56Test#retryAppliesRevisionOnLatestState
  ```
- Критерий приёмки:
  - тест зелёный: ревизия завершается без исключения;
  - цена A = 110.00 (фактор применён один раз);
  - цена B = 115.50 (фактор применён поверх свежего 105.00, а не
    поверх устаревшего 100.00 дважды).
- Подсказка (не решение): устаревший @Version — это не «поломка
  данных», а сигнал «кто-то изменил строку, пока ты считал» (см.
  тему 39). Правильный retry — НЕ перемножать старую копию, а
  повторить попытку на свежих данных: загрузить (внутри
  транзакции), применить, закоммитить; при конфликте — заново.
  Загрузка до цикла и повторное применение по одной и той же
  сущности — классическая ошибка.
