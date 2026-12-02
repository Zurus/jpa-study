package com.example.jpalab.sql;

import org.hibernate.resource.jdbc.spi.StatementInspector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Тема 25 (Flush и ActionQueue): перехват SQL-выражений для проверки
 * ПОРЯДКА выполнения операций ActionQueue.
 *
 * <p>Регистрируется как {@code hibernate.session_factory.statement_inspector}
 * (application.properties). Hibernate вызывает {@link #inspect(String)}
 * при создании каждого prepared statement; выражение попадает в буфер
 * ТЕКУЩЕГО потока только пока поток «вооружён» ({@link #start()} …
 * {@link #stop()}), иначе перехват ничего не делает (нулевая стоимость
 * для остальных тем).</p>
 *
 * <p>Использование в тесте:
 * <pre>{@code
 * SqlCapture.start();
 * try {
 *     // вызов метода студента (его транзакция выполняется в этом потоке)
 * } finally {
 *     SqlCapture.stop();
 * }
 * List<String> sql = SqlCapture.statements(); // в порядке выполнения
 * }</pre>
 * Буфер доступен и ПОСЛЕ {@link #stop()} — до следующего {@link #start()}
 * на этом потоке.</p>
 */
public class SqlCapture implements StatementInspector {

    private static final ThreadLocal<List<String>> BUFFER = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> ARMED = new ThreadLocal<>();

    /** Вооружает перехват на текущем потоке и очищает буфер. */
    public static void start() {
        BUFFER.set(new ArrayList<>());
        ARMED.set(Boolean.TRUE);
    }

    /** Разряжает перехват на текущем потоке; буфер остаётся доступен через {@link #statements()}. */
    public static void stop() {
        ARMED.set(Boolean.FALSE);
    }

    /**
     * SQL-выражения, перехваченные на текущем потоке после последнего
     * {@link #start()}, в порядке создания prepared statements.
     */
    public static List<String> statements() {
        List<String> buffer = BUFFER.get();
        return buffer == null ? Collections.emptyList() : List.copyOf(buffer);
    }

    @Override
    public String inspect(String sql) {
        if (Boolean.TRUE.equals(ARMED.get())) {
            BUFFER.get().add(sql);
        }
        return sql;
    }
}
