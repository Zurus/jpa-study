package com.example.jpalab.service;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ScenarioMultiProductRetryRepository;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;

/**
 * Тема 45, кейс 56: пакетная ценовая ревизия по нескольким
 * товарам с повтором при версионном конфликте.
 *
 * <p>Ревизия умножает цену каждого товара на {@code factor}.
 * Расчёт ревизии медленный (в методе есть пауза «расчёта»): за
 * время расчёта «параллельный» процесс может успеть закоммитить
 * своё изменение по одному из товаров. Версионный конфликт обязан
 * приводить к повтору ОДНОЙ попытки (все товары одной атомарной
 * транзакцией) поверх СВЕЖЕГО состояния товаров: множитель
 * применяется ровно один раз, поверх последнего значения.</p>
 */
@Service("scenarioMultiProductRetryService")
public class ScenarioMultiProductRetryService {

    private static final int MAX_ATTEMPTS = 5;

    private final ScenarioMultiProductRetryRepository repository;
    private final TransactionTemplate tx;

    public ScenarioMultiProductRetryService(ScenarioMultiProductRetryRepository repository,
                                            PlatformTransactionManager transactionManager) {
        this.repository = repository;
        this.tx = new TransactionTemplate(transactionManager);
    }

    /**
     * Применяет ревизию цен (цена × {@code factor}) ко всем товарам
     * из {@code names}.
     */
    public void applyPriceRevision(List<String> names, BigDecimal factor) {
        // Баг: копии загружаются ОДИН раз — до «расчёта» и до
        // цикла повторов: при конфликте повтор множит фактор
        // повторно по устаревшим копиям, а их устаревшая версия
        // никогда не совпадает с БД.
        List<Product> copies = names.stream()
                .map(n -> repository.findByName(n)
                        .orElseThrow(() -> new IllegalStateException("нет товара: " + n)))
                .toList();

        // «Медленный расчёт» ревизии — часть сценария (в это окно
        // закоммитивается параллельное изменение).
        try {
            Thread.sleep(300);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        for (int attempt = 0; ; attempt++) {
            if (attempt >= MAX_ATTEMPTS) {
                throw new IllegalStateException(
                        "retry exhausted: версионный конфликт не разрешён");
            }
            int conflicts = 0;
            for (Product product : copies) {
                product.setPrice(product.getPrice().multiply(factor));
                try {
                    repository.save(product);
                } catch (ObjectOptimisticLockingFailureException e) {
                    conflicts++;
                }
            }
            if (conflicts == 0) {
                return;
            }
        }
    }
}
