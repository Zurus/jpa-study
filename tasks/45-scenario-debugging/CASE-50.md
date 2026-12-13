# Кейс 50. Синхронизация коллекции с дубликатами

- Тема: Синхронизация коллекции + @ManyToMany (темы 36/16)
- Difficulty: 10/10
- Сценарий: интеграция зачисляет на курс список id студентов.
  «Грязные» данные: id одного и того же студента встречается во
  входном списке ДВАЖДЫ (повторная доставка). Контракт: студент
  попадает в курс ровно ОДИН раз — двойник обязан
  отфильтроваться на границе синхронизации, а не утонуть в
  промежуточной таблице `case50_course_students`. Сейчас
  дубликат проходит в коллекцию как есть и рвёт
  промежуточную таблицу (две ссылки на одного студента).
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/service/
  ScenarioCourseEnrollmentService.java`) и исправь его, чтобы
  дубликат во входном списке не создавал вторую связь
  «курс ↔ студент». Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/example/jpalab/service/
  ScenarioCourseEnrollmentService.java`):

```java
@Transactional
public int enroll(Long courseId, List<Long> studentIds) {
    Case50Course course = courseRepository.findById(courseId).orElseThrow();
    // Баг: входной список добавляется в коллекцию как есть —
    // дубликат id даёт вторую ссылку на того же студента.
    for (Long studentId : studentIds) {
        Case50Student student = studentRepository.findById(studentId).orElseThrow();
        course.getStudents().add(student);
        student.getCourses().add(course);
    }
    return course.getStudents().size();
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE50Test#duplicateInputDoesNotDuplicateJoinRows
```

- Критерий приёмки:
  - тест зелёный;
  - `enroll` возвращает 2 (двойник отфильтрован);
  - в `case50_course_students` по одному ряду на студента
    (native-SELECT: всего 2 ряда, для студента с дубликатом —
    ровно 1).
- Подсказка (не решение): входной список — данные от
  «неуверенного» внешнего источника; граница синхронизации
  обязана проверить, не добавлен ли элемент УЖЕ (в коллекции
  есть всё, что нужно для такой проверки).
