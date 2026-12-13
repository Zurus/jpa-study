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
 * Тема 45, кейс 50: студент курса.
 *
 * <p>Обратная (не владеющая) сторона связи: {@code mappedBy}
 * указывает на владельское множество {@code Case50Course.students}
 * (тема 16: @ManyToMany). Список, а не множество: интеграция
 * присылает id студентов списком, и «двойная» строка входа
 * обязана потеряться ровно на границе синхронизации, а не
 * утонуть в промежуточной таблице.</p>
 */
@Entity
@Table(name = "case50_students")
@Getter
@Setter
@NoArgsConstructor
public class Case50Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @ManyToMany(mappedBy = "students")
    private List<Case50Course> courses = new ArrayList<>();

    public Case50Student(String name) {
        this.name = name;
    }
}
