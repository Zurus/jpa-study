package com.jpalabbugs.c14;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Тема 45, кейс 14: денежная строка акции (ценностный тип).
 *
 * Поле встраивается в сущность {@code Promo} через {@code @Embedded} —
 * две колонки (amount, currency) в таблице сущности.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Money {

    private BigDecimal amount;

    private String currency;
}
