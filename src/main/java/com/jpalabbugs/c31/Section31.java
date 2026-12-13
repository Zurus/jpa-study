package com.jpalabbugs.c31;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Тема 45, кейс 31 (маппинг): секция отчёта.
 * Владелец связи — секция (FK case31_section.report_id).
 */
@Entity
@Table(name = "case31_section")
@Getter
@Setter
@NoArgsConstructor
public class Section31 {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40)
    private String title;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "report_id", nullable = false)
    private Report31 report;

    public Section31(String title) {
        this.title = title;
    }
}
