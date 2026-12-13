package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Case50Course;
import com.example.jpalab.entity.Case50Student;
import com.example.jpalab.repository.Case50CourseRepository;
import com.example.jpalab.repository.Case50StudentRepository;
import com.example.jpalab.service.ScenarioCourseEnrollmentService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 50 (10/10): синхронизация коллекции с
 * дубликатами.
 *
 * <p>Сценарий: интеграция зачисляет на курс список id
 * студентов (тема 36: синхронизация коллекции; тема 16:
 * @ManyToMany). «Грязные» данные: id одного и того же
 * студента встречается во входном списке ДВАЖДЫ (повторная
 * доставка). Контракт: студент попадает в курс ровно ОДИН
 * раз — двойник обязан отфильтроваться на границе
 * синхронизации, а не утонуть в промежуточной таблице
 * ({@code case50_course_students}). Сейчас дубликат проходит
 * в коллекцию как есть и рвёт промежуточную таблицу.</p>
 *
 * <p>До исправления тест красный. Найди баг
 * ({@code src/main/java/com/example/jpalab/service/
 * ScenarioCourseEnrollmentService.java}) и исправь его.
 * Тест менять нельзя.</p>
 */
@SpringBootTest
class CASE50Test {

    private static final String COURSE = "T45-50-COURSE";

    @Autowired
    private Case50CourseRepository courseRepository;

    @Autowired
    private Case50StudentRepository studentRepository;

    @Autowired
    private ScenarioCourseEnrollmentService service;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from case50_course_students where course_id in (select id from case50_courses where name = ?)", COURSE);
        jdbc.update("delete from case50_students where name like 'T45-50-%'");
        jdbc.update("delete from case50_courses where name = ?", COURSE);
    }

    @Test
    void duplicateInputDoesNotDuplicateJoinRows() {
        Case50Student s1 = studentRepository.save(new Case50Student("T45-50-S1"));
        Case50Student s2 = studentRepository.save(new Case50Student("T45-50-S2"));
        Case50Course course = courseRepository.save(new Case50Course(COURSE));

        // Входной список «грязный»: id s1 встречается дважды.
        int enrolled = service.enroll(course.getId(), List.of(s1.getId(), s2.getId(), s1.getId()));

        assertThat(enrolled)
                .as("на курс зачислены два студента (двойник отфильтрован)")
                .isEqualTo(2);

        Integer joinRows = jdbc.queryForObject(
                "select count(*) from case50_course_students where course_id = ?",
                Integer.class, course.getId());
        assertThat(joinRows)
                .as("в промежуточной таблице по одному ряду на студента")
                .isEqualTo(2);

        Long s1Rows = jdbc.queryForObject(
                "select count(*) from case50_course_students where course_id = ? and student_id = ?",
                Long.class, course.getId(), s1.getId());
        assertThat(s1Rows)
                .as("двух ссылок на одного студента быть не может")
                .isEqualTo(1L);
    }
}
