package com.example.itsupport.service;

import com.example.itsupport.model.Semester;
import com.example.itsupport.repository.SemesterRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class SemesterService {

    private final SemesterRepository repo;

    public SemesterService(SemesterRepository repo) {
        this.repo = repo;
    }

    @Transactional(readOnly = true)
    public List<Semester> findAll() {
        return repo.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public Optional<Semester> findById(Long id) {
        return repo.findById(id);
    }

    /** Returns the currently active semester, or empty if none is set. */
    @Transactional(readOnly = true)
    public Optional<Semester> findActive() {
        return repo.findByActiveTrue();
    }

    public Semester save(Semester semester) {
        return repo.save(semester);
    }

    /**
     * Atomically deactivates all semesters, then sets the chosen one active.
     * This guarantees at most one active semester.
     */
    public void setActive(Long id) {
        repo.deactivateAll();
        repo.findById(id).ifPresent(s -> {
            s.setActive(true);
            repo.save(s);
        });
    }

    public void deleteById(Long id) {
        repo.deleteById(id);
    }

    @Transactional(readOnly = true)
    public boolean existsByName(String name) {
        return repo.existsByName(name);
    }

    @Transactional(readOnly = true)
    public boolean existsByNameAndIdNot(String name, Long id) {
        return repo.existsByNameAndIdNot(name, id);
    }
}
