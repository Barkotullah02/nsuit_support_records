package com.example.itsupport.repository;

import com.example.itsupport.model.Department;
import com.example.itsupport.model.SupportTeamMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SupportTeamMemberRepository extends JpaRepository<SupportTeamMember, Long> {
    
    List<SupportTeamMember> findAllByOrderByNameAsc();
    
    List<SupportTeamMember> findByActiveOrderByNameAsc(Boolean active);
    
    List<SupportTeamMember> findByDepartmentOrderByNameAsc(Department department);
    
    List<SupportTeamMember> findByDepartmentAndActiveOrderByNameAsc(Department department, Boolean active);
}
