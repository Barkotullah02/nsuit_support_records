package com.example.itsupport.repository;

import com.example.itsupport.model.Issue;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IssueRepository extends JpaRepository<Issue, Long> {
    
    List<Issue> findAllByOrderByDescriptionAsc();
    
    List<Issue> findByActiveOrderByDescriptionAsc(Boolean active);
    
    Optional<Issue> findByDescription(String description);
    
    boolean existsByDescription(String description);
    
    boolean existsByDescriptionAndIdNot(String description, Long id);
    
    /** Issue autocomplete - top 10 active issues starting with query string. */
    @Query("SELECT i.description FROM Issue i WHERE i.active = true AND LOWER(i.description) LIKE LOWER(CONCAT(:q, '%')) ORDER BY i.description ASC")
    List<String> findIssueAutocomplete(@Param("q") String q);
}
