package com.example.itsupport.repository;

import com.example.itsupport.model.ActivityLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {

    /** All logs newest-first. */
    Page<ActivityLog> findAllByOrderByCreatedAtDesc(Pageable pageable);

    /** Filter by actor (username). */
    Page<ActivityLog> findByActorContainingIgnoreCaseOrderByCreatedAtDesc(
            String actor, Pageable pageable);

    /** Filter by action (exact). */
    Page<ActivityLog> findByActionOrderByCreatedAtDesc(String action, Pageable pageable);

    /** Filter by actor + action. */
    Page<ActivityLog> findByActorContainingIgnoreCaseAndActionOrderByCreatedAtDesc(
            String actor, String action, Pageable pageable);

    /** All distinct actor names for the filter dropdown. */
    @Query("SELECT DISTINCT l.actor FROM ActivityLog l ORDER BY l.actor")
    java.util.List<String> findDistinctActors();

    /** All distinct action codes for the filter dropdown. */
    @Query("SELECT DISTINCT l.action FROM ActivityLog l ORDER BY l.action")
    java.util.List<String> findDistinctActions();
}
