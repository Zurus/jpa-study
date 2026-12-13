package com.example.jpalab.tasks.t45;

import com.jpalabbugs.c06.Playlist;
import com.jpalabbugs.c06.Track;
import jakarta.persistence.EntityManager;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 06 (6/10): @OneToMany без cascade.
 *
 * Сценарий: создаётся новый плейлист сразу со своими треками (у треков
 * уже выставлена обратная ссылка). Сервис сохраняет только плейлист —
 * {@code em.persist(playlist)} — и ожидает, что треки сохранятся вместе
 * с ним. Фактически persist падает: в коллекции оказались transient-
 * треки, которых никто не сохраняет.
 *
 * Тестовый контекст поднимает ТОЛЬКО сущности кейса
 * ({@code com.jpalabbugs.c06.Playlist}, {@code com.jpalabbugs.c06.Track})
 * и свою H2-базу.
 *
 * До исправления тест красный (persist падает: треки transient).
 * Найди баг в маппинге (src/main/java/com/jpalabbugs/c06/Playlist.java)
 * и исправь его. Тест менять нельзя.
 */
@DataJpaTest(excludeAutoConfiguration = JpaRepositoriesAutoConfiguration.class)
@EntityScan("com.jpalabbugs.c06")
class CASE06Test {

    @PersistenceContext
    private EntityManager em;

    @Test
    void playlistIsSavedTogetherWithItsTracks() {
        Playlist playlist = new Playlist("Jazz classics");

        Track soWhat = new Track("So What");
        soWhat.setPlaylist(playlist);
        Track blueTrain = new Track("Blue Train");
        blueTrain.setPlaylist(playlist);

        playlist.getTracks().add(soWhat);
        playlist.getTracks().add(blueTrain);

        em.persist(playlist);
        em.flush();

        assertThat(soWhat.getId())
                .as("первому треку назначен id")
                .isNotNull();
        assertThat(blueTrain.getId())
                .as("второму треку назначен id")
                .isNotNull();

        Long rows = (Long) em.createNativeQuery(
                "select count(*) from case06_track where playlist_id is not null", Long.class)
                .getSingleResult();
        assertThat(rows)
                .as("оба трека плейлиста есть в БД")
                .isEqualTo(2L);
    }
}
