package com.jpalabbugs.c02;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Тема 45, кейс 02: ваучер с сквозной нумерацией.
 *
 * Бизнес-требование (аудит нумерации): первый выпущенный ваучер получает
 * номер 1, следующий — номер 2, и так далее.
 */
@Entity
@Table(name = "case02_voucher")
@Getter
@Setter
@NoArgsConstructor
public class Voucher {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "voucher_seq")
    @SequenceGenerator(name = "voucher_seq", sequenceName = "voucher_seq", allocationSize = 50, initialValue = 50)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;

    public Voucher(String code) {
        this.code = code;
    }
}
