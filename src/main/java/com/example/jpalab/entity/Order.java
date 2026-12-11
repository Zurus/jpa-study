package com.example.jpalab.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Builder.Default
    @Column(name = "order_date", nullable = false)
    private LocalDateTime orderDate = LocalDateTime.now();

    // Стартовое состояние (темы 12/19): product — обязательный (nullable = false).
    // Тема 37: агрегат Order + OrderItem не предполагает привязку заказа к
    // одному товару (товары задаются элементами items), поэтому колонка
    // product_id сделана nullable. Темы 12/19 это не затрагивает: их код
    // product в заказе устанавливает явно.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;

    // Тема 37 (Aggregate consistency: Order и OrderItems): статус заказа.
    // NEW — стартовое значение (@Builder.Default); переход в CANCELLED и
    // запрет изменений элементов CANCELLED-заказа — артефакты студента
    // (задания 07–08).
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private OrderStatus status = OrderStatus.NEW;

    // Тема 37: итоговая сумма заказа (сумма quantity * price по элементам).
    // Стартовое состояние — null; пересчёт после каждой синхронизации —
    // артефакт студента (задание 06).
    @Column(name = "total_amount", precision = 19, scale = 2)
    private BigDecimal totalAmount;

    // Тема 37: элементы заказа. Обратная сторона связи: владелец —
    // OrderItem.order (mappedBy). cascade = ALL + orphanRemoval —
    // механизм темы: элемент, вынутый из коллекции управляемого Order,
    // при flush получает DELETE (сирота). Механика самого маппинга —
    // тема 06; объект изучения темы 37 — согласованность агрегата.
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<OrderItem> items = new ArrayList<>();

    // Тема 41 (Идемпотентные операции БД): idempotency key создания заказа —
    // UNIQUE-колонка: повторный запрос с тем же clientOrderId возвращает уже
    // созданный заказ, дубликаты заказа и его элементов не появляются
    // (задание 02). Стартовое состояние — null; существующие заказы тем
    // 12/19/37 колонку не заполняют и не затрагивает (NULL не конфликтуют).
    @Column(name = "client_order_id", unique = true, length = 64)
    private String clientOrderId;

    // Тема 43 (Optimistic locking для агрегата): версионный номер
    // корня агрегата Order. Стартовый код (не решение): при каждом
    // UPDATE строки orders версия инкрементируется; устаревший
    // (stale) UPDATE отклоняется конфликтом (задания 03, 05–09).
    // Версия обновляется ТОЛЬКО у обновляемой строки (задание 10).
    @Version
    @Column(name = "version")
    private Long version;
}
