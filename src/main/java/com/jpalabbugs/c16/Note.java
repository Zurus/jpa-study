package com.jpalabbugs.c16;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Тема 45, кейс 16: служебная заметка.
 *
 * Поле {@code text} маппится через {@code NoteTextConverter};
 * текст может отсутствовать (null).
 */
@Entity
@Table(name = "case16_note")
@Getter
@Setter
@NoArgsConstructor
public class Note {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Convert(converter = NoteTextConverter.class)
    @Column(name = "text")
    private String text;

    public Note(String text) {
        this.text = text;
    }
}
