package com.example.itsupport.service;

import com.example.itsupport.model.Semester;
import com.example.itsupport.model.SupportRecord;
import com.example.itsupport.repository.SupportRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

/**
 * Service layer for {@link SupportRecord}.
 * Backed by {@link SupportRecordRepository} / MySQL.
 */
@Service
@Transactional
public class RecordService {

    private final SupportRecordRepository repo;

    public RecordService(SupportRecordRepository repo) {
        this.repo = repo;
    }

    // -- Read -----------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<SupportRecord> findAll() {
        return repo.findAllByOrderByReferenceNumberDesc();
    }

    @Transactional(readOnly = true)
    public List<SupportRecord> findAll(String statusFilter, String search) {
        boolean hasStatus = statusFilter != null && !statusFilter.isBlank();
        boolean hasSearch = search != null && !search.isBlank();

        if (hasStatus && hasSearch) {
            return repo.searchByStatus(statusFilter.toUpperCase(), search);
        } else if (hasStatus) {
            return repo.findByStatusOrderByReferenceNumberDesc(statusFilter.toUpperCase());
        } else if (hasSearch) {
            return repo.searchAll(search);
        } else {
            return repo.findAllByOrderByReferenceNumberDesc();
        }
    }

    @Transactional(readOnly = true)
    public List<SupportRecord> findAll(String statusFilter, String search, LocalDate fromDate, LocalDate toDate) {
        boolean hasStatus = statusFilter != null && !statusFilter.isBlank();
        boolean hasSearch = search != null && !search.isBlank();
        boolean hasFromDate = fromDate != null;
        boolean hasToDate = toDate != null;

        // No date filters - use existing method
        if (!hasFromDate && !hasToDate) {
            return findAll(statusFilter, search);
        }

        // Date range (both dates)
        if (hasFromDate && hasToDate) {
            if (hasStatus && hasSearch) {
                return repo.findByDateRangeStatusAndSearch(fromDate, toDate, statusFilter.toUpperCase(), search);
            } else if (hasStatus) {
                return repo.findByDateRangeAndStatus(fromDate, toDate, statusFilter.toUpperCase());
            } else if (hasSearch) {
                return repo.findByDateRangeAndSearch(fromDate, toDate, search);
            } else {
                return repo.findByDateRange(fromDate, toDate);
            }
        }

        // Only from date
        if (hasFromDate) {
            if (hasStatus && hasSearch) {
                return repo.findFromDateStatusAndSearch(fromDate, statusFilter.toUpperCase(), search);
            } else if (hasStatus) {
                return repo.findFromDateAndStatus(fromDate, statusFilter.toUpperCase());
            } else if (hasSearch) {
                return repo.findFromDateAndSearch(fromDate, search);
            } else {
                return repo.findFromDate(fromDate);
            }
        }

        // Only to date
        if (hasStatus && hasSearch) {
            return repo.findUpToDateStatusAndSearch(toDate, statusFilter.toUpperCase(), search);
        } else if (hasStatus) {
            return repo.findUpToDateAndStatus(toDate, statusFilter.toUpperCase());
        } else if (hasSearch) {
            return repo.findUpToDateAndSearch(toDate, search);
        } else {
            return repo.findUpToDate(toDate);
        }
    }

    @Transactional(readOnly = true)
    public Optional<SupportRecord> findById(Long id) {
        return repo.findById(id);
    }

    @Transactional(readOnly = true)
    public boolean existsById(Long id) {
        return repo.existsById(id);
    }

    // -- Dashboard counts (efficient, no full-table load) --------------------

    @Transactional(readOnly = true)
    public long count() {
        return repo.count();
    }

    @Transactional(readOnly = true)
    public long countByStatus(String status) {
        return repo.countByStatus(status);
    }

    @Transactional(readOnly = true)
    public List<SupportRecord> findTodayRecords() {
        return repo.findTodayRecords();
    }

    // -- Write ----------------------------------------------------------------

    public SupportRecord save(SupportRecord record) {
        return repo.save(record);
    }

    /**
     * Creates a brand-new record:
     *  • generates the immutable reference number from the issue text + explicit date
     *  • binds the currently active semester
     *  • sets createdAt to the provided date (allows super-admin backdating)
     */
    public SupportRecord create(SupportRecord record, Semester activeSemester, LocalDate recordDate) {
        record.setReferenceNumber(generateReferenceNumber(record.getIssue(), recordDate, activeSemester));
        record.setSemester(activeSemester);
        // Pre-set createdAt so @PrePersist leaves it untouched
        record.setCreatedAt(recordDate.atTime(java.time.LocalTime.now()));
        return repo.save(record);
    }

    /**
     * Convenience overload for non-backdating paths (uses today).
     */
    public SupportRecord create(SupportRecord record, Semester activeSemester) {
        return create(record, activeSemester, LocalDate.now());
    }

    /**
     * Updates an existing record while preserving its immutable fields
     * (referenceNumber, semester, createdAt).
     */
    public SupportRecord update(Long id, SupportRecord updated) {
        SupportRecord existing = repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Record not found: " + id));
        // Preserve immutable / server-owned fields
        updated.setSerial(id);
        updated.setReferenceNumber(existing.getReferenceNumber());
        updated.setSemester(existing.getSemester());
        updated.setCreatedBy(existing.getCreatedBy());
        updated.setCreatedAt(existing.getCreatedAt());
        return repo.save(updated);
    }

    public SupportRecord updateStatus(Long id, String newStatus) {
        SupportRecord existing = repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Record not found: " + id));
        existing.setStatus(newStatus);
        return repo.save(existing);
    }

    public SupportRecord updateNotes(Long id, String notes) {
        SupportRecord existing = repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Record not found: " + id));
        existing.setNotes(notes);
        return repo.save(existing);
    }

    /** Persist an already-loaded record entity (e.g. after attachment changes). */
    public SupportRecord saveRecord(SupportRecord record) {
        return repo.save(record);
    }

    public void deleteById(Long id) {
        repo.deleteById(id);
    }

    // -- Reference number generation -----------------------------------------

    /**
     * Generates a reference number with the pattern: PP-ddMMyy-NNN
     * PP   = first letter of first two words (uppercase), padded with 'X' if needed.
     * NNN  = semester-scoped sequence (001, 002, …), resets to 001 each new semester.
     */
    public String generateReferenceNumber(String issueText, LocalDate date, Semester semester) {
        String prefix = extractPrefix(issueText);
        String dateStr = date.format(DateTimeFormatter.ofPattern("ddMMyy"));
        int maxSeq = repo.findMaxSequenceForSemester(semester.getId());
        int seq = maxSeq + 1;
        // Width expands automatically: 3 digits minimum, more if needed
        int width = Math.max(3, String.valueOf(seq).length());
        return String.format("%s-%s-%0" + width + "d", prefix, dateStr, seq);
    }

    /**
     * Extracts a 2-letter uppercase prefix from the issue description.
     * Rule: first letter of each of the first two whitespace-separated words.
     * Fallback: first two alphanumeric characters; pad with 'X' if still short.
     */
    static String extractPrefix(String issue) {
        if (issue == null || issue.isBlank()) return "XX";
        String[] words = issue.trim().split("\\s+");
        String first  = firstLetter(words[0]);
        String second = words.length > 1 ? firstLetter(words[1]) : "";
        if (second.isEmpty()) {
            // single-word fallback: take first two letters of that word
            String clean = issue.replaceAll("[^A-Za-z0-9]", "");
            first  = clean.length() >= 1 ? String.valueOf(clean.charAt(0)).toUpperCase() : "X";
            second = clean.length() >= 2 ? String.valueOf(clean.charAt(1)).toUpperCase() : "X";
        }
        return (first + second).toUpperCase();
    }

    private static String firstLetter(String word) {
        String clean = word.replaceAll("[^A-Za-z0-9]", "");
        return clean.isEmpty() ? "" : String.valueOf(clean.charAt(0)).toUpperCase();
    }}