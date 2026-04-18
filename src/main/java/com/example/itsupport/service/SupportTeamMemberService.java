package com.example.itsupport.service;

import com.example.itsupport.model.Department;
import com.example.itsupport.model.SupportTeamMember;
import com.example.itsupport.repository.SupportTeamMemberRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class SupportTeamMemberService {

    @Autowired
    private SupportTeamMemberRepository teamMemberRepository;

    public List<SupportTeamMember> findAll() {
        return teamMemberRepository.findAllByOrderByNameAsc();
    }

    public List<SupportTeamMember> findActive() {
        return teamMemberRepository.findByActiveOrderByNameAsc(true);
    }

    public List<SupportTeamMember> findByDepartment(Department department) {
        return teamMemberRepository.findByDepartmentOrderByNameAsc(department);
    }

    public Optional<SupportTeamMember> findById(Long id) {
        return teamMemberRepository.findById(id);
    }

    public SupportTeamMember save(SupportTeamMember teamMember) {
        return teamMemberRepository.save(teamMember);
    }

    public void deleteById(Long id) {
        teamMemberRepository.deleteById(id);
    }
}
