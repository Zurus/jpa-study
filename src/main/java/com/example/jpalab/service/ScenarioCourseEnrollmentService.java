package com.example.jpalab.service;

import com.example.jpalab.entity.Case50Course;
import com.example.jpalab.entity.Case50Student;
import com.example.jpalab.repository.Case50CourseRepository;
import com.example.jpalab.repository.Case50StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Тема 45, кейс 50: зачисление студентов на курс.
 *
 * <p>Сценарий: интеграция присылает на курс список id студентов
 * (тема 36: синхронизация коллекции; тема 16: @ManyToMany).
 * «Грязные» данные: один и тот же id может встретиться в списке
 * ДВАЖДЫ (повторная доставка). Контракт: студент попадает в
 * курс ровно ОДИН раз — двойник во входном списке обязан
 * отфильтроваться на границе синхронизации.</p>
 */
@Service("scenarioCourseEnrollmentService")
public class ScenarioCourseEnrollmentService {

    private final Case50CourseRepository courseRepository;
    private final Case50StudentRepository studentRepository;

    public ScenarioCourseEnrollmentService(Case50CourseRepository courseRepository,
                                           Case50StudentRepository studentRepository) {
        this.courseRepository = courseRepository;
        this.studentRepository = studentRepository;
    }

    /**
     * Зачисляет на курс студентов из {@code studentIds} (входной
     * список может содержать дубликаты id).
     *
     * @return количество студентов, зачисленных на курс
     */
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
}
