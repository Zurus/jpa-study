package com.example.jpalab.repository;

import com.example.jpalab.entity.Memo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Репозиторий темы 27 (Soft delete): заметки.
 *
 * Связанные поиск-методы — инфраструктура для заданий темы;
 * при добавлении {@code @Where} на {@link Memo} все они
 * автоматически начинают видеть только не удалённые записи.
 */
public interface MemoRepository extends JpaRepository<Memo, Long> {

    List<Memo> findByTitleContaining(String title);

    List<Memo> findByTitleStartingWith(String prefix);
}
