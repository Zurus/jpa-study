package com.jpalabbugs.c15;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Тема 45, кейс 15: корень иерархии документов (SINGLE_TABLE).
 *
 * В одной таблице {@code case15_doc} живут все документы; типы
 * отличаются только заполненными колонками. Отчётная схема фиксирует
 * колонку-дискриминатор {@code doctype} со значениями {@code PDF} /
 * {@code ODT} — BI-отчёты читают её напрямую.
 */
@Entity
@Table(name = "case15_doc")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@Getter
@Setter
@NoArgsConstructor
public abstract class Doc {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    public Doc(String title) {
        this.title = title;
    }
}
