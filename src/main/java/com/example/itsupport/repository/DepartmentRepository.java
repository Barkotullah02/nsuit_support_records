package com.example.itsupport.repository;

import com.example.itsupport.model.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DepartmentRepository extends JpaRepository<Department, Long> {
    
    List<Department> findAllByOrderByNameAsc();
    
    List<Department> findByActiveOrderByNameAsc(Boolean active);
    
    Optional<Department> findByName(String name);
    
    boolean existsByName(String name);
    
    boolean existsByNameAndIdNot(String name, Long id);
}
