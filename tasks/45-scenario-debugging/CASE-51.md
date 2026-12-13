# Кейс 51. Bulk delete и orphanRemoval

- Тема: Bulk delete с orphanRemoval (тема 33)
- Difficulty: 1/10
- Сценарий: «Чистка» категории: удалить все её товары, саму категорию
  оставить. У товаров есть элементы `product_items` (связь
  `Product.items` с cascade = ALL + orphanRemoval): при правильном
  удалении вместе с товаром должны уйти и его элементы. Сейчас метод
  «чистки» использует bulk-DELETE, который не проходит через JPA:
  cascade / orphanRemoval не срабатывают, дочерние строки остаются,
  внешний ключ `product_items.product_id` нарушается, операция
  роняется исключением целостности.
- Что нужно сделать: найди баг и исправь его так, чтобы все товары
  категории удалялись вместе с их элементами, а категория
  оставалась в БД. Тест менять нельзя.
- Дефектный стартовый код:
  - `src/main/java/com/example/jpalab/service/ScenarioBulkCategoryService.java`

  ```java
  @Transactional
  public int deleteProductsOfCategory(Long categoryId) {
      Category category = categoryRepository.findById(categoryId)
              .orElseThrow(() -> new IllegalStateException("нет категории: " + categoryId));
      List<Product> products = productRepository.findByCategory(category);
      // Баг: bulk-DELETE не проходит через JPA: cascade /
      // orphanRemoval не срабатывают, дочерние строки
      // (product_items и служебные таблицы) не удаляются —
      // внешний ключ product_items.product_id нарушается.
      productRepository.deleteAllInBatch(products);
      return products.size();
  }
  ```
- Тест для проверки:
  ```bash
  mvn -Dtest=com.example.jpalab.tasks.t45.CASE51Test#deleteCategoryProductsRemovesTheirItems
  ```
- Критерий приёмки:
  - тест зелёный;
  - все товары категории удалены, элементов `product_items` у них
    больше нет (осиротевших строк нет);
  - сама категория осталась в БД.
- Подсказка (не решение): bulk-DELETE (например `deleteAllInBatch`)
  — это «сырой» SQL, JPA его не видит: ни cascade, ни orphanRemoval,
  ни слушатели не срабатывают (см. тему 33). Удали сущности так,
  чтобы JPA провёл их через EntityManager, — и дочерние строки
  уйдут вместе с ними.
