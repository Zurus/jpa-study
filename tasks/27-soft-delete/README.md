# Тема 27. Soft delete

## О теме

Soft delete (логическое удаление) — приём, при котором «удалённая» запись
не физически удаляется из таблицы, а помечается (флаг, дата). Записи
сохраняются для аудита, восстановления и аналитики — ценой того, что
все запросы приложения обязаны учитывать флаг.

В Hibernate soft delete реализуется парой аннотаций (вместе или по
отдельности):

- `@SQLDelete(sql = "...")` — заменяет `DELETE`, который генерирует
  `em.remove(...)`: вместо удаления строки выполняется указанный
  UPDATE (обычно `UPDATE ... SET deleted = true WHERE id = ?`).
- `@Where(clause = "deleted = false")` — добавляет условие ко ВСЕМ
  выборкам JPA для сущности: JPQL, Criteria, связанные поиск-методы
  репозитория, `em.find`, каскадные загрузки. Условие вставляется в
  WHERE каждого запроса к этой таблице — в том числе в
  `em.find`/`findById`.

Ключевые свойства, которые разбирает тема:

- **soft delete — это UPDATE.** `em.remove` больше не отправляет
  `DELETE FROM`: перехват SQL показывает ровно один UPDATE на «удалённую»
  сущность, а физическая строка остаётся в таблице.
- **`@Where` действует только на JPA.** JPQL и native-запросы различаются:
  `select count(m) from Memo m` не видит удалённые, а
  `select count(*) from memos` — видит все строки. Отчёты «мимо JPA»
  обязаны фильтровать флаг сами.
- **удаление мгновенно для persistence context.** Повторный `find`
  в той же транзакции после `em.remove` уже не находит сущность —
  она «мертва» для контекста, но строка в БД жива.
- **уникальные ограничения не знают про soft delete.** `UNIQUE`-колонка
  удалённой записи по-прежнему «занята»: сохранить новую запись с тем
  же значением не удаётся (constraint violation) — один из главных
  практических рисков.
- **восстановление — это UPDATE в обратную сторону.**
  `deleted = false` возвращает запись в мир видимых: тот же `id`,
  те же данные.
- **bulk-удаление дороже.** N логических удалений через `em.remove` —
  это N отдельных UPDATE (каждый сущностный, без bulk), а не одно
  выражение; при этом `@Where` продолжает фильтровать.
- **физический DELETE — «лазейка» и предел.** Native-`DELETE`
  (или `@SQLRestriction`-обход) действительно стирает строку и
  освобождает уникальные значения — но теряет историю.

## Что в теме

1. Soft delete через `@SQLDelete` + `@Where` на `Memo` (строка остаётся,
   `findById` больше не видит).
2. Форма SQL: ровно один `UPDATE memos` и ноль `DELETE FROM memos`.
3. `@Where` во всех JPA-запросах, но не в native-запросе.
4. Восстановление записи (restore) через native UPDATE.
5. Контраст «мёртв для persistence context, жив в БД».
6. Риск уникальности: title, занятый удалённой строкой, не освободить.
7. Риск устаревшей (detached) копии: `em.remove` detached бросает
   `IllegalArgumentException`.
8. Стоимость bulk-удаления: 5 записей = 5 UPDATE, а не bulk-DELETE.
9. Физический DELETE как «лазейка»: освобождает unique-title.
10. Сводный риск-отчёт по семейству записей.

## Артефакт студента

Один накопительный сервис в `src/main/java`:

- пакет `com.example.jpalab.service`, класс `SoftDeleteService`,
  `@Service("softDeleteService")`;
- `@PersistenceContext EntityManager` + `MemoRepository` +
  `TransactionTemplate`;
- 10 методов, каждый в своей транзакции (см. «Стартовый код» в
  заданиях 01–10):

| Задание | Метод | Что делает |
|---------|-------|------------|
| 01 | `softDeleteReport(long id)` | soft delete + отчёт: строка в БД, `deleted`, видимость JPA |
| 02 | `softDeleteById(long id)` | «удаление» сущности; форма SQL — UPDATE, не DELETE |
| 03 | `visibilityReport(String titleFragment)` | видимость: finder / JPQL / native |
| 04 | `restoreReport(long id)` | restore через native UPDATE |
| 05 | `sameTxVisibilityReport(long id)` | контраст PC vs БД |
| 06 | `titleReuseReport(String title)` | попытка заново занять unique-title |
| 07 | `detachedRemoveReport(long id)` | `em.remove` detached-копии |
| 08 | `bulkSoftDeleteByTitlePrefix(String prefix)` | «массовое» логическое удаление |
| 09 | `hardDeleteReport(String title)` | физический DELETE + освобождение title |
| 10 | `softDeleteRiskReport(int n)` | сводный риск-отчёт по семейству записей |

Методы накапливаются: каждое следующее задание добавляет свой метод,
не меняя прежние.

## Конвенции

- Тесты: `src/test/java/com/example/jpalab/tasks/27-soft-delete/TASK01Test.java` … `TASK10Test.java`,
  пакет `com.example.jpalab.tasks.t27`, `@SpringBootTest`.
- Проверка:
  `mvn -Dtest=com.example.jpalab.tasks.t27.TASK01Test#softDeleteKeepsRowInDatabase`
  (полные команды — в каждом `TASK-XX.md`).
- Инфраструктура: сущность `Memo` (таблица `memos`) и `MemoRepository`
  уже созданы в `src/main` — **без** soft-delete аннотаций; задание 01
  добавляет `@SQLDelete` и `@Where`. `SqlCapture` (тема 25) используется
  заданиями 02 и 08.
- Тесты зелёные только после правильной реализации; решения в
  `src/main` не кладутся, каталога `answers/` нет.
