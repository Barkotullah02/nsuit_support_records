package com.example.itsupport.service;

import com.example.itsupport.model.Department;
import com.example.itsupport.repository.DepartmentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class DepartmentService {

    @Autowired
    private DepartmentRepository departmentRepository;

    public List<Department> findAll() {
        return departmentRepository.findAllByOrderByNameAsc();
    }

    public List<Department> findActive() {
        return departmentRepository.findByActiveOrderByNameAsc(true);
    }

    public Optional<Department> findById(Long id) {
        return departmentRepository.findById(id);
    }

    public Department save(Department department) {
        return departmentRepository.save(department);
    }

    public void deleteById(Long id) {
        departmentRepository.deleteById(id);
    }

    public boolean existsByName(String name) {
        return departmentRepository.existsByName(name);
    }

    public boolean existsByNameAndIdNot(String name, Long id) {
        return departmentRepository.existsByNameAndIdNot(name, id);
    }
}
