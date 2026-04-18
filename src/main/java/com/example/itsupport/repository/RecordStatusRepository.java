package com.example.itsupport.repository;

import com.example.itsupport.model.RecordStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RecordStatusRepository extends JpaRepository<RecordStatus, Long> {

    List<RecordStatus> findAllByOrderBySortOrderAscCodeAsc();

    List<RecordStatus> findByActiveOrderBySortOrderAscCodeAsc(boolean active);

    Optional<RecordStatus> findByCode(String code);

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, Long id);
}
