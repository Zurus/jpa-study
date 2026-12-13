package com.jpalabbugs.c15;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Тема 45, кейс 15: ODT-документ (подкласс корня {@code Doc}).
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class OdtDoc extends Doc {

    @Column(name = "pages")
    private Integer pages;

    public OdtDoc(String title, Integer pages) {
        super(title);
        this.pages = pages;
    }
}
