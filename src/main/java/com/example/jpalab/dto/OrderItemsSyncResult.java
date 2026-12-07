package com.example.jpalab.dto;

/**
 * Тема 37 (Aggregate consistency: Order и OrderItems): отчёт о полной
 * синхронизации Order.items с входным списком {@link OrderItemDto}.
 *
 * <p>{@code created} — создано новых элементов (DTO без id);
 * {@code updated} — обновлено существующих (DTO со своим id);
 * {@code deleted} — удалено элементов, отсутствующих во входной
 * коллекции; {@code ignored} — не применено DTO (чужой или
 * несуществующий id). Итоговая сумма заказа (totalAmount) читается
 * тестом из таблицы orders (native-SELECT), в отчёте не дублируется.</p>
 */
public record OrderItemsSyncResult(int created, int updated, int deleted, int ignored) {
}
