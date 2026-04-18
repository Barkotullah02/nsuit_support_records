package com.example.itsupport.service;

import com.example.itsupport.model.ActivityLog;
import com.example.itsupport.repository.ActivityLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service for recording and querying audit / activity log entries.
 */
@Service
@Transactional
public class ActivityLogService {

    private final ActivityLogRepository repo;

    public ActivityLogService(ActivityLogRepository repo) {
        this.repo = repo;
    }

    // -- Write ---------------------------------------------------------------

    /**
     * Log a basic action (no old/new diff).
     */
    public void log(String actor, String action, String entityType, String entityId, String detail) {
        ActivityLog entry = new ActivityLog();
        entry.setActor(actor);
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetail(detail);
        repo.save(entry);
    }

    /**
     * Log a critical action with old/new value diff.
     */
    public void logWithDiff(String actor, String action, String entityType, String entityId,
                            String detail, String oldValue, String newValue) {
        ActivityLog entry = new ActivityLog();
        entry.setActor(actor);
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetail(detail);
        entry.setOldValue(oldValue);
        entry.setNewValue(newValue);
        repo.save(entry);
    }

    /**
     * Returns the username of the currently authenticated user,
     * or "system" if no authentication context is available.
     */
    public static String currentUser() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return "system";
        String name = auth.getName();
        return name == null || name.equals("anonymousUser") ? "system" : name;
    }

    // -- Read ----------------------------------------------------------------

    @Transactional(readOnly = true)
    public Page<ActivityLog> findAll(Pageable pageable) {
        return repo.findAllByOrderByCreatedAtDesc(pageable);
    }

    @Transactional(readOnly = true)
    public Page<ActivityLog> findFiltered(String actor, String action, Pageable pageable) {
        boolean hasActor  = actor  != null && !actor.isBlank();
        boolean hasAction = action != null && !action.isBlank();

        if (hasActor && hasAction) {
            return repo.findByActorContainingIgnoreCaseAndActionOrderByCreatedAtDesc(actor, action, pageable);
        } else if (hasActor) {
            return repo.findByActorContainingIgnoreCaseOrderByCreatedAtDesc(actor, pageable);
        } else if (hasAction) {
            return repo.findByActionOrderByCreatedAtDesc(action, pageable);
        } else {
            return repo.findAllByOrderByCreatedAtDesc(pageable);
        }
    }

    @Transactional(readOnly = true)
    public List<String> findDistinctActors() {
        return repo.findDistinctActors();
    }

    @Transactional(readOnly = true)
    public List<String> findDistinctActions() {
        return repo.findDistinctActions();
    }
}
