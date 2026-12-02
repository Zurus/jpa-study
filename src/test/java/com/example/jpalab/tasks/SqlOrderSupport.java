package com.example.jpalab.tasks;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Тема 25 (Flush и ActionQueue): помощник для проверки ОТНОСИТЕЛЬНОГО
 * ПОРЯДКА SQL-выражений, перехваченных {@code com.example.jpalab.sql.SqlCapture}.
 *
 * Тесты не зависят от точного текста сгенерированного Hibernate SQL:
 * используется только тип операции (INSERT/UPDATE/DELETE) и таблица.
 */
public final class SqlOrderSupport {

    /** INSERT в таблицу категорий. */
    public static final String INSERT_CATEGORIES = "insert\\s+into\\s+categories\\b";
    /** INSERT в таблицу товаров. */
    public static final String INSERT_PRODUCTS = "insert\\s+into\\s+products\\b";
    /** UPDATE строк товаров. */
    public static final String UPDATE_PRODUCTS = "update\\s+products\\b";
    /** DELETE строк товаров. */
    public static final String DELETE_PRODUCTS = "delete\\s+from\\s+products\\b";
    /** DELETE строк категорий. */
    public static final String DELETE_CATEGORIES = "delete\\s+from\\s+categories\\b";
    /** DELETE строк элементной коллекции tags (auxiliary-таблица). */
    public static final String DELETE_PRODUCT_TAGS = "delete\\s+from\\s+product_tags\\b";
    /** COUNT-запрос по таблице товаров (сценарий persist + flush + query). */
    public static final String SELECT_COUNT_PRODUCTS = "select\\s+count.*from\\s+products\\b";

    private SqlOrderSupport() {
    }

    /** Только DML-выражения (INSERT/UPDATE/DELETE) в порядке выполнения. */
    public static List<String> dml(List<String> all) {
        List<String> out = new ArrayList<>();
        for (String sql : all) {
            String head = sql.trim().toLowerCase();
            if (head.startsWith("insert") || head.startsWith("update") || head.startsWith("delete")) {
                out.add(sql);
            }
        }
        return out;
    }

    /** Индекс ПЕРВОГО выражения, совпадающего с шаблоном (регистр не важен), либо -1. */
    public static int firstIndex(List<String> all, String regex) {
        Pattern p = Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
        for (int i = 0; i < all.size(); i++) {
            if (p.matcher(all.get(i)).find()) {
                return i;
            }
        }
        return -1;
    }

    /** Индекс ПОСЛЕДНЕГО выражения, совпадающего с шаблоном (регистр не важен), либо -1. */
    public static int lastIndex(List<String> all, String regex) {
        Pattern p = Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
        for (int i = all.size() - 1; i >= 0; i--) {
            if (p.matcher(all.get(i)).find()) {
                return i;
            }
        }
        return -1;
    }

    /** Сколько выражений совпадает с шаблоном (регистр не важен). */
    public static int count(List<String> all, String regex) {
        Pattern p = Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
        int n = 0;
        for (String sql : all) {
            if (p.matcher(sql).find()) {
                n++;
            }
        }
        return n;
    }
}
