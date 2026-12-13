package com.example.jpalab.tasks.t45;

import com.example.jpalab.sql.SqlCapture;
import com.jpalabbugs.c04.Box;
import com.jpalabbugs.c04.BoxItem;
import jakarta.persistence.EntityManager;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 04 (4/10): @OneToMany без mappedBy (двойное владение).
 *
 * Сценарий: склад перекладывает предмет из коробки A в коробку B
 * (вынимают из коллекции источника, кладут в коллекцию цели, выставляют
 * обратную ссылку). Ожидается, что FK предмета сместится ОДНИМ UPDATE по
 * таблице {@code case04_box_item}: у двунаправленной ассоциации владелец
 * FK — одна сторона, вторая сторона — зеркало. Сейчас обе стороны
 * «владеют» ссылкой: маппинг коллекции без mappedBy при живой обратной
 * {@code @ManyToOne}-ссылке.
 *
 * Тестовый контекст поднимает ТОЛЬКО сущности кейса
 * ({@code com.jpalabbugs.c04.Box}, {@code com.jpalabbugs.c04.BoxItem})
 * и свою H2-базу.
 *
 * До исправления тест красный. Найди баг в маппинге
 * (src/main/java/com/jpalabbugs/c04/Box.java) и исправь его.
 * Тест менять нельзя.
 */
@DataJpaTest(excludeAutoConfiguration = JpaRepositoriesAutoConfiguration.class)
@EntityScan("com.jpalabbugs.c04")
class CASE04Test {

    @PersistenceContext
    private EntityManager em;

    @Test
    void reparentingItemMovesFkWithSingleUpdate() {
        // структура: FK живёт на case04_box_item.box_id, джойн-таблицы быть не должно
        List<String> tables = em.createNativeQuery(
                "select table_name from information_schema.tables where table_schema = 'PUBLIC'")
                .getResultList();
        assertThat(tables)
                .as("в схему не добавлена лишняя джойн-таблица case04_box_items (факт: %s)", tables)
                .doesNotContain("CASE04_BOX_ITEMS");

        Box source = new Box("A");
        Box target = new Box("B");
        em.persist(source);
        em.persist(target);

        BoxItem item = new BoxItem("Gadget");
        item.setBox(source);
        em.persist(item);
        em.flush();
        em.clear();

        // читаем из БД, чтобы исключить влияние L1-кэша
        Long sourceId = (Long) em.createNativeQuery(
                "select id from case04_box where name = 'A'", Long.class).getSingleResult();
        Long targetId = (Long) em.createNativeQuery(
                "select id from case04_box where name = 'B'", Long.class).getSingleResult();
        Long itemId = (Long) em.createNativeQuery(
                "select id from case04_box_item where label = 'Gadget'", Long.class).getSingleResult();

        // перекладываем предмет в новую транзакцию состояния
        Box sourcePc = em.find(Box.class, sourceId);
        Box targetPc = em.find(Box.class, targetId);
        BoxItem itemPc = em.find(BoxItem.class, itemId);
        sourcePc.getItems().remove(itemPc);
        targetPc.getItems().add(itemPc);
        itemPc.setBox(targetPc);

        SqlCapture.start();
        try {
            em.flush();
        } finally {
            SqlCapture.stop();
        }

        List<String> updates = SqlCapture.statements().stream()
                .map(String::toLowerCase)
                .filter(s -> s.startsWith("update case04_box_item"))
                .toList();
        assertThat(updates)
                .as("перекладывание предмета — ровно один UPDATE по case04_box_item; факт: %s", SqlCapture.statements())
                .hasSize(1);

        Long fk = (Long) em.createNativeQuery(
                "select box_id from case04_box_item where id = :id", Long.class)
                .setParameter("id", itemId)
                .getSingleResult();
        assertThat(fk)
                .as("FK предмета указывает на коробку B")
                .isEqualTo(targetId);
    }
}
