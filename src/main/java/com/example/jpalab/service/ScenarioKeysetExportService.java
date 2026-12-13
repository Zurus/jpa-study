package com.example.jpalab.service;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ScenarioKeysetExportRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Тема 45, кейс 52: экспорт каталога «дальше по курсору»,
 * постранично, в порядке роста id.
 *
 * <p>Между страницами в каталог вмешиваются внешние процессы
 * (удаляют снятые с продажи строки) — экспорт обязан продолжать
 * двигаться дальше без пропусков и без повторных строк: каждая
 * существующая строка попадает в экспорт ровно один раз.</p>
 */
@Service("scenarioKeysetExportService")
public class ScenarioKeysetExportService {

    private final ScenarioKeysetExportRepository repository;

    // Баг: OFFSET-стратегия — «место» в экспорте хранится номером
    // страницы-счётчиком, а не id последней строки предыдущей
    // страницы.
    private int page = 0;

    public ScenarioKeysetExportService(ScenarioKeysetExportRepository repository) {
        this.repository = repository;
    }

    /** Начать новый экспорт (сбросить курсор). */
    public void reset() {
        page = 0;
    }

    /**
     * Следующая страница экспорта: до {@code size} id, порядок
     * роста id, строки «после» предыдущей страницы.
     */
    @Transactional(readOnly = true)
    public List<Long> nextPage(int size) {
        // Баг: OFFSET-окно: пока между страницами удаляют строки
        // с маленькими id, окно «сдвигается» и строки пропускаются.
        Page<Product> result = repository.findAll(
                PageRequest.of(page, size, Sort.by("id").ascending()));
        page++;
        return result.getContent().stream().map(Product::getId).toList();
    }
}
