package com.example.itsupport.service;

import com.example.itsupport.model.Issue;
import com.example.itsupport.repository.IssueRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class IssueService {

    @Autowired
    private IssueRepository issueRepository;

    public List<Issue> findAll() {
        return issueRepository.findAllByOrderByDescriptionAsc();
    }

    public List<Issue> findActive() {
        return issueRepository.findByActiveOrderByDescriptionAsc(true);
    }

    public Optional<Issue> findById(Long id) {
        return issueRepository.findById(id);
    }

    public Issue save(Issue issue) {
        return issueRepository.save(issue);
    }

    public void deleteById(Long id) {
        issueRepository.deleteById(id);
    }

    public boolean existsByDescription(String description) {
        return issueRepository.existsByDescription(description);
    }

    public boolean existsByDescriptionAndIdNot(String description, Long id) {
        return issueRepository.existsByDescriptionAndIdNot(description, id);
    }
    
    public List<String> findIssueAutocomplete(String query) {
        return issueRepository.findIssueAutocomplete(query);
    }
}
