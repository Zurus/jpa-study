package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ScenarioKeysetExportService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 52 (2/10): keyset-пагинация при изменении данных.
 *
 * <p>Экспортёр выгружает каталог «дальше по курсору», постранично,
 * в порядке роста id. Между страницами внешние процессы удаляют
 * строки (снятые с продажи товары). Экспорт обязан продолжать
 * двигаться дальше БЕЗ ПРОПУСКОВ и без повторных строк: каждая
 * существующая строка попадает в экспорт ровно один раз.
 * Сейчас курсор — счётчик страниц (OFFSET), а не id последней
 * строки предыдущей страницы (keyset): окно сдвигается и строки
 * пропускаются.</p>
 *
 * <p>До исправления тест красный. Найди баг
 * (src/main/java/com/example/jpalab/service/
 * ScenarioKeysetExportService.java) и исправь его.
 * Тест менять нельзя.</p>
 */
@SpringBootTest
class CASE52Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ScenarioKeysetExportService service;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from product_items where product_id in "
                + "(select id from products where name like 'T45-52-%')");
        jdbc.update("delete from products where name like 'T45-52-%'");
    }

    @Test
    void exportCursorSurvivesRowDeletion() {
        List<Long> ids = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            ids.add(productRepository.save(Product.builder()
                    .name("T45-52-P" + i)
                    .price(BigDecimal.TEN)
                    .stockQuantity(0)
                    .build()).getId());
        }

        service.reset();
        List<Long> page1 = service.nextPage(2);
        assertThat(page1)
                .as("первая страница")
                .containsExactly(ids.get(0), ids.get(1));

        // Внешний процесс убирает первую строку МЕЖДУ страницами.
        jdbc.update("delete from products where id = ?", ids.get(0));

        List<Long> page2 = service.nextPage(2);
        List<Long> page3 = service.nextPage(2);

        assertThat(page2)
                .as("после удаления строки экспорт идёт дальше по id, "
                        + "не пропуская строку (keyset: id > последней "
                        + "строки предыдущей страницы)")
                .containsExactly(ids.get(2), ids.get(3));
        assertThat(page3)
                .containsExactly(ids.get(4), ids.get(5));
        assertThat(service.nextPage(2))
                .as("экспорт закончен")
                .isEmpty();

        List<Long> exported = new ArrayList<>();
        exported.addAll(page1);
        exported.addAll(page2);
        exported.addAll(page3);
        assertThat(exported)
                .as("каждая существующая строка попала в экспорт ровно "
                        + "один раз (удалённая строка не мешает)")
                .containsExactly(ids.get(0), ids.get(1), ids.get(2),
                        ids.get(3), ids.get(4), ids.get(5));
    }
}
