package com.example.itsupport.service;

import com.example.itsupport.model.RecordStatus;
import com.example.itsupport.repository.RecordStatusRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class RecordStatusService {

    private final RecordStatusRepository repo;

    public RecordStatusService(RecordStatusRepository repo) {
        this.repo = repo;
    }

    @Transactional(readOnly = true)
    public List<RecordStatus> findAll() {
        return repo.findAllByOrderBySortOrderAscCodeAsc();
    }

    @Transactional(readOnly = true)
    public List<RecordStatus> findAllActive() {
        return repo.findByActiveOrderBySortOrderAscCodeAsc(true);
    }

    @Transactional(readOnly = true)
    public Optional<RecordStatus> findById(Long id) {
        return repo.findById(id);
    }

    @Transactional(readOnly = true)
    public boolean codeExists(String code) {
        return repo.existsByCode(code.toUpperCase());
    }

    @Transactional(readOnly = true)
    public boolean codeExistsForOther(String code, Long excludeId) {
        return repo.existsByCodeAndIdNot(code.toUpperCase(), excludeId);
    }

    public RecordStatus save(RecordStatus status) {
        return repo.save(status);
    }

    public void deleteById(Long id) {
        repo.deleteById(id);
    }
}
