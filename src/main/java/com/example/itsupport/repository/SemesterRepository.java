package com.example.itsupport.repository;

import com.example.itsupport.model.Semester;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface SemesterRepository extends JpaRepository<Semester, Long> {

    List<Semester> findAllByOrderByCreatedAtDesc();

    Optional<Semester> findByActiveTrue();

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);

    /** Deactivates every semester in a single UPDATE before setting a new one active. */
    @Modifying
    @Query("UPDATE Semester s SET s.active = false")
    void deactivateAll();
}
