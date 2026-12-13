package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.StockMove;
import com.example.jpalab.repository.StockMoveRepository;
import com.example.jpalab.service.ScenarioStockCountService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 25 (5/10): flush перед запросом.
 *
 * Сценарий: {@code ScenarioStockCountService.countMovesForSymbol}
 * добавляет движение по складу ({@code StockMove}, SEQUENCE-идентификатор
 * — INSERT откладывается до flush) и сразу считает число движений по
 * этому символу. Результат должен УЧИТЫВАТЬ только что добавленное
 * движение.
 *
 * Здесь выключен автоматический flush ({@code FlushModeType.COMMIT}:
 * flush только в момент commit), но перед подсчётом flush явно не
 * вызывается — SELECT читает таблицу до записи INSERT и считает на одну
 * строку меньше.
 *
 * До исправления тест красный. Исправь
 * (src/main/java/com/example/jpalab/service/ScenarioStockCountService.java)
 * так, чтобы запрос считал новое движение (flush перед запросом).
 * Тест менять нельзя.
 */
@SpringBootTest
class CASE25Test {

    private static final String SYMBOL = "T45-25";

    @Autowired
    private StockMoveRepository moveRepository;

    @Autowired
    private ScenarioStockCountService countService;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from stock_moves where symbol = 'T45-25'");
    }

    @Test
    void countIncludesJustAddedMove() {
        moveRepository.save(StockMove.of(SYMBOL, 1));
        moveRepository.save(StockMove.of(SYMBOL, 2));

        long count = countService.countMovesForSymbol(SYMBOL, 5);

        assertThat(count)
                .as("подсчёт должен учитывать только что добавленное движение (2 + 1)")
                .isEqualTo(3);
    }
}
