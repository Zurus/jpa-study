package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Case22Wallet;
import com.example.jpalab.repository.Case22WalletRepository;
import com.example.jpalab.service.ScenarioWalletTransferService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Тема 45, кейс 22 (2/10): перевод между кошельками без транзакции.
 *
 * Сценарий: {@code ScenarioWalletTransferService.transfer} списывает
 * сумму с одного кошелька и зачисляет на другой; после списания
 * выполняется контроль — баланс списываемого кошелька не должен уйти в
 * минус, иначе перевод отклоняется.
 *
 * Метод не обёрнут в транзакцию: запись списания
 * ({@code repository.save}) фиксируется собственной (авто-)транзакцией,
 * а затем контроль отклоняет перевод. В итоге списание остаётся
 * закоммиченным, зачисления не происходит — деньги «исчезают».
 *
 * До исправления тест красный. Найди баг
 * (src/main/java/com/example/jpalab/service/ScenarioWalletTransferService.java)
 * и исправь его: перевод должен быть атомарным. Тест менять нельзя.
 */
@SpringBootTest
class CASE22Test {

    private static final String FROM = "T45-22-FROM";
    private static final String TO = "T45-22-TO";

    @Autowired
    private Case22WalletRepository walletRepository;

    @Autowired
    private ScenarioWalletTransferService transferService;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from case22_wallet where owner like 'T45-22%'");
    }

    private java.math.BigDecimal balanceOf(String owner) {
        return jdbc.queryForObject(
                "select balance from case22_wallet where owner = ?", java.math.BigDecimal.class, owner);
    }

    @Test
    void rejectedTransferLeavesBothWalletsUnchanged() {
        Case22Wallet from = walletRepository.save(Case22Wallet.builder()
                .owner(FROM).balance(new BigDecimal("100.00")).build());
        Case22Wallet to = walletRepository.save(Case22Wallet.builder()
                .owner(TO).balance(new BigDecimal("0.00")).build());

        // Пытаемся списать 150 с кошелька, где 100: после списания баланс -50
        // и контроль отклоняет перевод.
        assertThatThrownBy(() -> transferService.transfer(from.getId(), to.getId(), new BigDecimal("150.00")))
                .as("перевод отклонён контролем (overdraft)")
                .isInstanceOf(IllegalStateException.class);

        java.math.BigDecimal fromBalance = balanceOf(FROM);
        java.math.BigDecimal toBalance = balanceOf(TO);
        assertThat(fromBalance.add(toBalance))
                .as("отклонённый перевод не должен менять суммарный баланс: деньги не "
                        + "исчезают и не появляются (ожидаемо 100.00)")
                .isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(toBalance)
                .as("на получателя ничего не зачислено")
                .isEqualByComparingTo(BigDecimal.ZERO);
    }
}
