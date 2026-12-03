# Задание 01. Soft delete через @SQLDelete и @Where

- Тема: Soft delete
- Difficulty: 1/10
- Что нужно сделать:
  1. В `src/main/java/com/example/jpalab/entity/Memo.java` добавьте на
     сущность `Memo` две аннотации:
     - `@org.hibernate.annotations.SQLDelete(sql = "...")` — вместо
       физического DELETE выполнять UPDATE по id, помечающий запись
       удалённой (флаг `deleted`);
     - `@org.hibernate.annotations.Where(clause = "...")` — все
       загрузки JPA для сущности фильтровать только «живые» записи.
  2. В `src/main/java/com/example/jpalab/service/SoftDeleteService.java`
     создайте сервис (имя бина — `softDeleteService`) с методом
     задания.
- Стартовый код:

```java
package com.example.jpalab.service;

import com.example.jpalab.entity.Memo;
import com.example.jpalab.repository.MemoRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.HashMap;
import java.util.Map;

@Service("softDeleteService")
public class SoftDeleteService {

    @PersistenceContext
    private EntityManager em;

    private final MemoRepository memoRepository;
    private final TransactionTemplate tx;

    public SoftDeleteService(MemoRepository memoRepository,
                             PlatformTransactionManager transactionManager) {
        this.memoRepository = memoRepository;
        this.tx = new TransactionTemplate(transactionManager);
    }

    /**
     * Логически удаляет заметку с указанным id (em.remove) и после
     * commit составляет отчёт:
     * <ul>
     *   <li>{@code rowExists} (Boolean) — существует ли физическая
     *       строка с этим id в таблице memos (проверка мимо JPA,
     *       например через native-запрос);</li>
     *   <li>{@code deletedFlag} (Boolean) — значение deleted у этой
     *       строки в БД;</li>
     *   <li>{@code foundById} (Boolean) — находит ли запись
     *       memoRepository.findById после «удаления».</li>
     * </ul>
     */
    public Map<String, Object> softDeleteReport(long id) {
        // 1) в транзакции: em.find(id), em.remove(найдено)
        // 2) после commit: rowExists, deletedFlag, foundById
        throw new UnsupportedOperationException("TASK-01");
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t27.TASK01Test#softDeleteKeepsRowInDatabase
```

- Критерий приёмки:
  - тест зелёный;
  - после `softDeleteReport` в таблице memos строка с этим id
    существует, её deleted = true, а `findById` записью не
    возвращается;
  - `@SQLDelete` и `@Where` стоят на сущности `Memo`.
- Подсказка (не решение):
  - `@SQLDelete` принимает готовое SQL-выражение с параметром `?`
    на месте id;
  - clause у `@Where` — условие без ключевого слова WHERE.
