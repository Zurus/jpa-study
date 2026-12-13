package com.example.jpalab.service;

import com.example.jpalab.entity.User;
import com.example.jpalab.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Тема 45, кейс 55: восстановление логически удалённого
 * пользователя.
 *
 * <p>Soft delete — UPDATE флага {@code deleted} (строка остаётся
 * в таблице). Restore — обратный UPDATE той же строки: тот же
 * id, тот же email, {@code deleted = false}.</p>
 */
@Service("scenarioUserRestoreService")
public class ScenarioUserRestoreService {

    private final UserRepository userRepository;

    public ScenarioUserRestoreService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Восстанавливает логически удалённого пользователя по email.
     *
     * @return id восстановленной строки
     */
    @Transactional
    public Long restoreByEmail(String email) {
        User user = userRepository.findByEmail(email).stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("нет пользователя с email: " + email));
        // Баг: вместо «снятия метки» с найденной строки создаётся
        // «восстановленная копия» — новая строка с теми же
        // уникальными email/username (дубль и нарушение UNIQUE).
        User restored = new User(user.getEmail(), user.getUsername());
        restored.setDeleted(false);
        return userRepository.save(restored).getId();
    }
}
