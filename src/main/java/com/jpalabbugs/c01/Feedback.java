package com.jpalabbugs.c01;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Тема 45, кейс 01: отзыв клиента.
 *
 * Стартовое (дефектное) состояние: сценарий «сохранить отзыв и получить
 * его id» в тесте CASE01Test падает. Баг — в маппинге этой сущности.
 */
@Entity
@Table(name = "case01_feedback")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Feedback {

    // первичный ключ отзыва
    private Long id;

    @Column(nullable = false, length = 200)
    private String text;

    public Feedback(String text) {
        this.text = text;
    }
}
