package com.example.jpalab.tasks.t45;

import com.example.jpalab.repository.StockMoveRepository;
import com.example.jpalab.service.ScenarioStockLoadService;
import com.example.jpalab.sql.SqlCapture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 26 (6/10): массовая выгрузка без батчинга.
 *
 * Сценарий: {@code ScenarioStockLoadService.loadStockMoves} грузит в БД
 * 30 движений {@code StockMove} (SEQUENCE-идентификатор — INSERT можно
 * откладывать и объединять в JDBC-батчи). В контексте кейса включён
 * {@code hibernate.jdbc.batch_size=10}.
 *
 * Сейчас в цикле после каждой записи вызывается явный {@code em.flush()}
 * — каждый INSERT выполняется отдельным SQL-выражением и батч не
 * набирается: 30 выражений вместо 1.
 *
 * До исправления тест красный. Исправь
 * (src/main/java/com/example/jpalab/service/ScenarioStockLoadService.java)
 * так, чтобы все вставки ушли одним батчем, сохранив число строк.
 * Тест менять нельзя.
 */
@SpringBootTest(properties = "spring.jpa.properties.hibernate.jdbc.batch_size=10")
class CASE26Test {

    private static final String SYMBOL = "T45-26";
    private static final int N = 30;

    @Autowired
    private StockMoveRepository moveRepository;

    @Autowired
    private ScenarioStockLoadService stockLoadService;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from stock_moves where symbol = 'T45-26'");
    }

    @Test
    void bulkLoadGoesThroughOneBatch() {
        List<String> sql;
        int saved;
        SqlCapture.start();
        try {
            saved = stockLoadService.loadStockMoves(SYMBOL, N);
        } finally {
            SqlCapture.stop();
        }
        sql = SqlCapture.statements();

        assertThat(saved).as("метод возвращает число записанных строк").isEqualTo(N);

        Integer rows = jdbc.queryForObject(
                "select count(*) from stock_moves where symbol = ?", Integer.class, SYMBOL);
        assertThat(rows).as("в БД оказалось ровно N строк").isEqualTo(N);

        long insertStatements = sql.stream()
                .filter(q -> q.trim().toLowerCase().startsWith("insert into stock_moves"))
                .count();
        assertThat(insertStatements)
                .as("с включённым batch_size все вставки одного окна должны уйти одним "
                        + "батчем (1 SQL-выражение), а не по одной на строку")
                .isEqualTo(1);
    }
}
