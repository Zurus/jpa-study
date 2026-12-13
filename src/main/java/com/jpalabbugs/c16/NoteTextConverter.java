package com.jpalabbugs.c16;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Тема 45, кейс 16: конвертер текста заметки.
 *
 * Прави модуля: в БД текст хранится в верхнем регистре (индекс поиска
 * ожидает uppercase), в приложении — в нижнем. Заметка может не иметь
 * текста вовсе (null) — такие строки в БД тоже легальны.
 */
@Converter
public class NoteTextConverter implements AttributeConverter<String, String> {

    @Override
    public String convertToDatabaseColumn(String attribute) {
        return attribute.trim().toUpperCase();
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        return dbData.toLowerCase();
    }
}
