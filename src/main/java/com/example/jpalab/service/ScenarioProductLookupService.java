package com.example.jpalab.service;

import com.example.jpalab.entity.Product;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Тема 45, кейс 29: getReference возвращает прокси, а не реальную сущность.
 *
 * Сценарий: метод возвращает товар по id либо {@code null}, если такого
 * товара нет (по нему дальше принимается решение: создать/пропустить).
 *
 * Проблема: для загрузки используется {@code em.getReference}. Это НЕ
 * читает строку из БД, а создаёт LAZY-прокси по первичному ключу — и
 * делает это даже для НЕ СУЩЕСТВУЮЩЕГО id. Поэтому метод никогда не
 * возвращает {@code null}: на несуществующий товар приходит «пустой»
 * прокси, и проверка {@code != null} обманывается.
 *
 * Исправь так, чтобы для отсутствующего товара метод возвращал
 * {@code null}, а для существующего — реальную загруженную сущность.
 */
@Service
public class ScenarioProductLookupService {

    @PersistenceContext
    private EntityManager em;

    @Transactional(readOnly = true)
    public Product findProductOrNull(Long id) {
        // getReference не ходит в БД и всегда возвращает прокси (никогда null).
        return em.getReference(Product.class, id);
    }
}
