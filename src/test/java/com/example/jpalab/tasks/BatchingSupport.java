package com.example.jpalab.tasks;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Тема 26 (JDBC batching и saveAll()): помощник для подсчёта DML-операций
 * таблиц stock_moves / stock_moves_identity / stock_notes / products
 * в SQL, перехваченном SqlCapture, и проверки группировки по таблицам.
 *
 * <p>Регулярные выражения в константах — для нормализованной строки
 * (пробельные сведения в один, нижний регистр): якорь ^ означает начало
 * оператора, \b после имени таблицы защищает от "stock_moves_identity".
 */
public final class BatchingSupport {

    public static final String INSERT_STOCK_MOVES = "^insert\\s+into\\s+stock_moves\\b";
    public static final String INSERT_STOCK_MOVES_IDENTITY = "^insert\\s+into\\s+stock_moves_identity\\b";
    public static final String INSERT_STOCK_NOTES = "^insert\\s+into\\s+stock_notes\\b";
    public static final String UPDATE_STOCK_MOVES = "^update\\s+stock_moves\\b";
    public static final String UPDATE_STOCK_NOTES = "^update\\s+stock_notes\\b";
    public static final String UPDATE_PRODUCTS = "^update\\s+products\\b";

    private BatchingSupport() {
    }

    private static String flat(String sql) {
        return sql.replaceAll("\\s+", " ").toLowerCase().trim();
    }

    /** Сколько заявленных SQL-выражений соответствуют шаблону (без учёта регистра). */
    public static int count(List<String> sql, String regex) {
        Pattern p = Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
        int n = 0;
        for (String s : sql) {
            if (p.matcher(flat(s)).find()) {
                n++;
            }
        }
        return n;
    }

    /**
     * Количество «переключений таблиц» в последовательности SQL, состоящей из
     * выражений шаблонов reA и reB (прочие выражения игнорируются):
     * чередование ABA...B даёт 2*n-1 переключений,
     * сгруппированное A...AB...B — ровно 1.
     * Если таких выражений меньше двух, возвращает 0.
     */
    public static int transitions(List<String> sql, String reA, String reB) {
        Pattern a = Pattern.compile(reA, Pattern.CASE_INSENSITIVE);
        Pattern b = Pattern.compile(reB, Pattern.CASE_INSENSITIVE);
        Character prev = null;
        int switches = 0;
        int total = 0;
        for (String s : sql) {
            String f = flat(s);
            Character c;
            if (a.matcher(f).find()) {
                c = 'A';
            } else if (b.matcher(f).find()) {
                c = 'B';
            } else {
                continue;
            }
            total++;
            if (prev != null && !prev.equals(c)) {
                switches++;
            }
            prev = c;
        }
        return total >= 2 ? switches : 0;
    }
}
