package com.example.jpalab.service;

import com.example.jpalab.entity.User;
import com.example.jpalab.repository.UserRepository;
import org.springframework.stereotype.Service;

/**
 * Тема 45, кейс 38: soft delete и уникальные ограничения.
 *
 * <p>Сценарий: учётные записи удаляются «логически» (флаг
 * {@code deleted}, физическая строка остаётся в таблице). Контракт:
 * после soft delete EMAIL освобождается — новый пользователь с тем же
 * email должен создаваться (UNIQUE-колонка «не помнит»
 * логически удалённые записи).</p>
 */
@Service("scenarioAccountService")
public class ScenarioAccountService {

    private final UserRepository userRepository;

    public ScenarioAccountService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User create(String email, String username) {
        User user = new User(email, username);
        user.setDeleted(false);
        return userRepository.save(user);
    }

    public void softDelete(Long id) {
        User user = userRepository.findById(id).orElseThrow();
        user.setDeleted(true);
        userRepository.save(user);
    }
}
