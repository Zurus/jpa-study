package com.jpalabbugs.c18;

import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Тема 45, кейс 18: тикет техподдержки с метками.
 *
 * По договору с BI метки тикета лежат в таблице {@code case18_label_values}
 * (колонки: {@code ticket_id}, {@code label_value}) — один элемент
 * метки на строку.
 */
@Entity
@Table(name = "case18_ticket")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String title;

    @ElementCollection
    @Builder.Default
    private Set<String> labels = new LinkedHashSet<>();

    public Ticket(String title, Set<String> labels) {
        this.title = title;
        this.labels = labels;
    }
}
