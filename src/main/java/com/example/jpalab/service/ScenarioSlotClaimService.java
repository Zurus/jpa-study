package com.example.jpalab.service;

import com.example.jpalab.entity.Case49SlotClaim;
import com.example.jpalab.repository.Case49SlotClaimRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Тема 45, кейс 49: фиксация слота с историей.
 *
 * <p>Сценарий: слот фиксируется «прозрачно»: если по ключу уже
 * есть АКТИВНАЯ фиксация, она снимается (строка остаётся в
 * истории с флагом active=false), и создаётся новая активная
 * (тема 38: уникальность «среди активных» — неактивные строки
 * не должны блокировать новую). Контракт: повторная фиксация
 * (обновление) всегда проходит, в итоге ровно одна активная
 * фиксация на ключ, история сохраняется.</p>
 */
@Service("scenarioSlotClaimService")
public class ScenarioSlotClaimService {

    private final Case49SlotClaimRepository repository;

    public ScenarioSlotClaimService(Case49SlotClaimRepository repository) {
        this.repository = repository;
    }

    /**
     * Фиксирует слот: снимает активную фиксацию (если есть) и
     * создаёт новую активную.
     *
     * @return id новой фиксации
     */
    @Transactional
    public Long claim(String claimKey) {
        repository.findByClaimKeyAndActive(claimKey, true)
                .ifPresent(old -> old.setActive(false));
        return repository.save(new Case49SlotClaim(claimKey, true)).getId();
    }
}
