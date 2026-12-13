package com.example.jpalab.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * Тема 45, кейс 50: курс со студентами (владелец @ManyToMany).
 *
 * <p>Синхронизация коллекции «курс -> студенты» по списку id:
 * владелец — этот курс, промежуточная таблица
 * {@code case50_course_students} (тема 16: @ManyToMany,
 * тема 36: синхронизация коллекции). Контракт: студент
 * попадает в курс ровно ОДИН раз, даже если входной список
 * содержит его id дважды.</p>
 */
@Entity
@Table(name = "case50_courses")
@Getter
@Setter
@NoArgsConstructor
public class Case50Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @ManyToMany
    @JoinTable(
            name = "case50_course_students",
            joinColumns = @JoinColumn(name = "course_id"),
            inverseJoinColumns = @JoinColumn(name = "student_id"))
    private List<Case50Student> students = new ArrayList<>();

    public Case50Course(String name) {
        this.name = name;
    }
}
