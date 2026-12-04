# Задание 04. MANDATORY: только внутри транзакции вызывающего

- Тема: @Transactional: propagation и rollback
- Difficulty: 4/10
- Что нужно сделать:
Добавить метод в `com.example.jpalab.service.ProductService`:

Установить товару `productId` категорию с именем `categoryName`
(категория уже существует в БД — найти её по имени, например, JPQL).

Требование: метод обязан выполняться ТОЛЬКО внутри уже открытой
транзакции вызывающего. При вызове без транзакции тело не выполняется
вообще — прокси бросает `IllegalTransactionStateException`.
- Стартовый код:
```java
@Transactional(propagation = Propagation.MANDATORY)
public void moveProductToCategory(Long productId, String categoryName) {
    // TODO
}
```
- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t19.TASK04Test#mandatoryRequiresCallerTransaction
```

- Критерий приёмки:

- прямой вызов (без транзакции): бросается
  `IllegalTransactionStateException`; в БД ничего не изменилось —
  категория не создана, `category_id` товара по-прежнему NULL;
- вызов внутри `TransactionTemplate`: категория установлена,
  изменение закоммичено.

- Подсказка (не решение):

MANDATORY — «транзакция обязательна, свою не создавать». Это способ
задокументировать и гарантировать контракт «метод — часть транзакции
вызывающего», а не «метод сам по себе транзакция».
