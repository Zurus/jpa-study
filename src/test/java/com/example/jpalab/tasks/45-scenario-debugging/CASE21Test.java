package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.Case21AuditLogRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ScenarioAuditService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Тема 45, кейс 21 (1/10): REQUIRES_NEW внутри того же класса.
 *
 * Сценарий: {@code ScenarioAuditService.adjustStockAndAudit} меняет
 * остаток товара и пишет строку аудита, а затем (в этом же сценарии)
 * основная операция падает и откатывается. Строка аудита описывает «что
 * пытались сделать» и должна СОХРАНИТЬСЯ: она пишется в отдельной
 * транзакции с распространением REQUIRES_NEW (свой commit).
 *
 * Сейчас вызов {@code writeAudit} идёт напрямую внутри класса
 * (self-invocation) — без прокси, поэтому REQUIRES_NEW не действует и
 * строка аудита уезжает вместе с откатом основной операции.
 *
 * До исправления тест красный. Найди баг
 * (src/main/java/com/example/jpalab/service/ScenarioAuditService.java)
 * и исправь его. Тест менять нельзя.
 */
@SpringBootTest
class CASE21Test {

    private static final String NAME = "T45-21-ITEM";

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private Case21AuditLogRepository auditRepository;

    @Autowired
    private ScenarioAuditService auditService;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from products where name = 'T45-21-ITEM'");
        jdbc.update("delete from case21_audit_log where subject = 'T45-21-ITEM'");
    }

    @Test
    void auditRowSurvivesMainOperationRollback() {
        Product product = productRepository.save(Product.builder()
                .name(NAME)
                .price(new BigDecimal("10.00"))
                .stockQuantity(10)
                .build());

        assertThatThrownBy(() -> auditService.adjustStockAndAudit(product.getId(), -5, true))
                .as("основная операция в сценарии падает")
                .isInstanceOf(IllegalStateException.class);

        Integer stock = jdbc.queryForObject(
                "select stock_quantity from products where name = ?", Integer.class, NAME);
        assertThat(stock)
                .as("основная операция откатилась: остаток вернулся к 10")
                .isEqualTo(10);

        long auditCount = auditRepository.countBySubject(NAME);
        assertThat(auditCount)
                .as("строка аудита закоммичена в отдельной (REQUIRES_NEW) транзакции и "
                        + "должна пережить откат основной операции")
                .isEqualTo(1);
    }
}
