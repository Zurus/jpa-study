package com.example.jpalab.exception;

/**
 * Тема 45, кейс 19: ошибка синхронизации цен (checked).
 *
 * Бросается, когда партия изменений цен не проходит валидацию.
 */
public class ScenarioSyncException extends Exception {

    public ScenarioSyncException(String message) {
        super(message);
    }
}
