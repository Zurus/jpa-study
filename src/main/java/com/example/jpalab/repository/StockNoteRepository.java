package com.example.jpalab.repository;

import com.example.jpalab.entity.StockNote;
import org.springframework.data.jpa.repository.JpaRepository;

/** Репозиторий темы 26: заметки по складу (SEQUENCE). */
public interface StockNoteRepository extends JpaRepository<StockNote, Long> {

}
