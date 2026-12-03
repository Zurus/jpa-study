package com.example.jpalab.tasks.t27;

import com.example.jpalab.entity.Memo;
import com.example.jpalab.repository.MemoRepository;
import com.example.jpalab.tasks.TaskTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 27, задание 07 (7/10): риск soft delete — «устаревшая» копия.
 * После commit инстанция становится detached; при попытке em.remove
 * такой копии Hibernate бросает IllegalArgumentException
 * («Removing a detached instance»), а строка (которую уже логически
 * удалил внешний процесс) остаётся в БД.
 */
@SpringBootTest
class TASK07Test {

    @Autowired
    private MemoRepository memoRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ApplicationContext applicationContext;

    private TransactionTemplate tx;

    @BeforeEach
    void setUp() {
        tx = new TransactionTemplate(transactionManager);
    }

    @AfterEach
    void cleanup() {
        tx.executeWithoutResult(status -> memoRepository.deleteAll());
    }

    private Object requireService() {
        try {
            return applicationContext.getBean("softDeleteService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'softDeleteService'. Создайте @Service "
                    + "com.example.jpalab.service.SoftDeleteService в src/main/java.", e);
        }
    }

    private Long save(String title, String body) {
        return tx.execute(status -> memoRepository.save(new Memo(title, body)).getId());
    }

    @Test
    void detachedRemoveOfStaleCopyFails() {
        Long id = save("T27-07-stale", "stale copy");

        Map<String, Object> report = TaskTestSupport.invoke(requireService(),
                "detachedRemoveReport", new Class<?>[]{long.class}, id);

        assertThat(report).as("detachedRemoveReport должна вернуть Map с ключами "
                + "detachedLoaded / externallySoftDeleted / removeExceptionClass "
                + "/ stillPhysicallyPresent").isNotNull();
        assertThat(report.get("detachedLoaded"))
                .as("в первой транзакции запись загрузилась (managed), "
                        + "после commit стала detached")
                .isEqualTo(true);
        assertThat(report.get("externallySoftDeleted"))
                .as("внешний process (native UPDATE) пометил строку deleted=true")
                .isEqualTo(true);
        assertThat(report.get("removeExceptionClass"))
                .as("em.remove detached-копии бросает "
                        + "IllegalArgumentException — Hibernate не принимает detached")
                .isEqualTo("java.lang.IllegalArgumentException");
        assertThat(report.get("stillPhysicallyPresent"))
                .as("сбоев не произошло — строка цела в БД")
                .isEqualTo(true);

        // Контроль состояния БД мимо JPA:
        assertThat(jdbc.queryForObject("select count(*) from memos where id = ?",
                Integer.class, id)).as("строка на месте").isEqualTo(1);
        assertThat(jdbc.queryForObject("select deleted from memos where id = ?",
                Boolean.class, id)).as("и помечена удалённой").isTrue();
    }
}
