package com.example.itsupport.repository;

import com.example.itsupport.model.SupportRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface SupportRecordRepository extends JpaRepository<SupportRecord, Long> {

    /** All records by reference number ascending. */
    List<SupportRecord> findAllByOrderByReferenceNumberDesc();

    /** Filter by status, ordered by reference number ascending. */
    List<SupportRecord> findByStatusOrderByReferenceNumberDesc(String status);

    /** Full-text search across name, reference number, issue, and student/staff ID. */
    @Query("SELECT r FROM SupportRecord r WHERE " +
           "LOWER(r.name) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(r.referenceNumber) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(r.issue) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(r.studentId) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "ORDER BY r.referenceNumber DESC")
    List<SupportRecord> searchAll(@Param("q") String query);

    /** Search filtered by status. */
    @Query("SELECT r FROM SupportRecord r WHERE r.status = :status AND (" +
           "LOWER(r.name) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(r.referenceNumber) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(r.issue) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(r.studentId) LIKE LOWER(CONCAT('%', :q, '%'))) " +
           "ORDER BY r.referenceNumber DESC")
    List<SupportRecord> searchByStatus(@Param("status") String status, @Param("q") String query);

    /** Dashboard count helpers - avoids loading all records. */
    long countByStatus(String status);

    /**
     * Count how many records already exist for a given reference prefix and calendar date.
     * Used to generate the next daily sequence number (001-999).
     * prefix example: "LA", datePrefix example: "2026/03/03"
     */
    @Query(value = "SELECT COUNT(*) FROM support_records " +
                   "WHERE reference_number LIKE CONCAT(:prefix, '-', :dateStr, '-%')",
           nativeQuery = true)
    long countByRefPrefixAndDate(@Param("prefix") String prefix, @Param("dateStr") String dateStr);

    /**
     * Count ALL records created on a given calendar date (universal daily counter).
     * Used for the new universal reference number sequence regardless of prefix.
     */
    @Query("SELECT COUNT(r) FROM SupportRecord r WHERE DATE(r.createdAt) = :date")
    long countAllByDate(@Param("date") LocalDate date);

    /**
     * Find the maximum sequence number (last numeric segment) for all reference
     * numbers within a given semester. Returns 0 if no records exist yet.
     * Used to generate the next semester-scoped sequence (001, 002, …).
     */
    @Query(value = "SELECT COALESCE(MAX(CAST(SUBSTRING_INDEX(reference_number, '-', -1) AS UNSIGNED)), 0) " +
                   "FROM support_records WHERE semester_id = :semesterId",
           nativeQuery = true)
    int findMaxSequenceForSemester(@Param("semesterId") Long semesterId);

    /** Issue autocomplete - top 10 distinct issues starting with query string. */
    @Query(value = "SELECT DISTINCT issue FROM support_records WHERE issue LIKE CONCAT(:q, '%') LIMIT 10",
           nativeQuery = true)
    List<String> findIssueAutocomplete(@Param("q") String q);

    /** Find records created today. */
    @Query("SELECT r FROM SupportRecord r WHERE DATE(r.createdAt) = CURRENT_DATE ORDER BY r.serial DESC")
    List<SupportRecord> findTodayRecords();

    // ===== DATE FILTERING QUERIES =====

    /** Filter by date range (from date to date). */
    @Query("SELECT r FROM SupportRecord r WHERE DATE(r.createdAt) >= :fromDate AND DATE(r.createdAt) <= :toDate ORDER BY r.referenceNumber DESC")
    List<SupportRecord> findByDateRange(@Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);

    /** Filter from date (to today). */
    @Query("SELECT r FROM SupportRecord r WHERE DATE(r.createdAt) >= :fromDate ORDER BY r.referenceNumber DESC")
    List<SupportRecord> findFromDate(@Param("fromDate") LocalDate fromDate);

    /** Filter up to date (from beginning). */
    @Query("SELECT r FROM SupportRecord r WHERE DATE(r.createdAt) <= :toDate ORDER BY r.referenceNumber DESC")
    List<SupportRecord> findUpToDate(@Param("toDate") LocalDate toDate);

    /** Filter by date range and status. */
    @Query("SELECT r FROM SupportRecord r WHERE DATE(r.createdAt) >= :fromDate AND DATE(r.createdAt) <= :toDate " +
           "AND r.status = :status ORDER BY r.referenceNumber DESC")
    List<SupportRecord> findByDateRangeAndStatus(@Param("fromDate") LocalDate fromDate, 
                                                   @Param("toDate") LocalDate toDate,
                                                   @Param("status") String status);

    /** Filter from date and status. */
    @Query("SELECT r FROM SupportRecord r WHERE DATE(r.createdAt) >= :fromDate AND r.status = :status ORDER BY r.referenceNumber DESC")
    List<SupportRecord> findFromDateAndStatus(@Param("fromDate") LocalDate fromDate, @Param("status") String status);

    /** Filter up to date and status. */
    @Query("SELECT r FROM SupportRecord r WHERE DATE(r.createdAt) <= :toDate AND r.status = :status ORDER BY r.referenceNumber DESC")
    List<SupportRecord> findUpToDateAndStatus(@Param("toDate") LocalDate toDate, @Param("status") String status);

    /** Filter by date range and search. */
    @Query("SELECT r FROM SupportRecord r WHERE DATE(r.createdAt) >= :fromDate AND DATE(r.createdAt) <= :toDate " +
           "AND (LOWER(r.name) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(r.referenceNumber) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(r.issue) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(r.studentId) LIKE LOWER(CONCAT('%', :q, '%'))) " +
           "ORDER BY r.referenceNumber DESC")
    List<SupportRecord> findByDateRangeAndSearch(@Param("fromDate") LocalDate fromDate, 
                                                   @Param("toDate") LocalDate toDate,
                                                   @Param("q") String query);

    /** Filter from date and search. */
    @Query("SELECT r FROM SupportRecord r WHERE DATE(r.createdAt) >= :fromDate " +
           "AND (LOWER(r.name) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(r.referenceNumber) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(r.issue) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(r.studentId) LIKE LOWER(CONCAT('%', :q, '%'))) " +
           "ORDER BY r.referenceNumber DESC")
    List<SupportRecord> findFromDateAndSearch(@Param("fromDate") LocalDate fromDate, @Param("q") String query);

    /** Filter up to date and search. */
    @Query("SELECT r FROM SupportRecord r WHERE DATE(r.createdAt) <= :toDate " +
           "AND (LOWER(r.name) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(r.referenceNumber) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(r.issue) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(r.studentId) LIKE LOWER(CONCAT('%', :q, '%'))) " +
           "ORDER BY r.referenceNumber DESC")
    List<SupportRecord> findUpToDateAndSearch(@Param("toDate") LocalDate toDate, @Param("q") String query);

    /** Filter by date range, status, and search. */
    @Query("SELECT r FROM SupportRecord r WHERE DATE(r.createdAt) >= :fromDate AND DATE(r.createdAt) <= :toDate " +
           "AND r.status = :status AND (LOWER(r.name) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(r.referenceNumber) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(r.issue) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(r.studentId) LIKE LOWER(CONCAT('%', :q, '%'))) " +
           "ORDER BY r.referenceNumber DESC")
    List<SupportRecord> findByDateRangeStatusAndSearch(@Param("fromDate") LocalDate fromDate, 
                                                         @Param("toDate") LocalDate toDate,
                                                         @Param("status") String status,
                                                         @Param("q") String query);

    /** Filter from date, status, and search. */
    @Query("SELECT r FROM SupportRecord r WHERE DATE(r.createdAt) >= :fromDate " +
           "AND r.status = :status AND (LOWER(r.name) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(r.referenceNumber) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(r.issue) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(r.studentId) LIKE LOWER(CONCAT('%', :q, '%'))) " +
           "ORDER BY r.referenceNumber DESC")
    List<SupportRecord> findFromDateStatusAndSearch(@Param("fromDate") LocalDate fromDate,
                                                      @Param("status") String status,
                                                      @Param("q") String query);

    /** Filter up to date, status, and search. */
    @Query("SELECT r FROM SupportRecord r WHERE DATE(r.createdAt) <= :toDate " +
           "AND r.status = :status AND (LOWER(r.name) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(r.referenceNumber) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(r.issue) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(r.studentId) LIKE LOWER(CONCAT('%', :q, '%'))) " +
           "ORDER BY r.referenceNumber DESC")
    List<SupportRecord> findUpToDateStatusAndSearch(@Param("toDate") LocalDate toDate,
                                                      @Param("status") String status,
                                                      @Param("q") String query);

    // ===== SEMESTER REPORT AGGREGATION QUERIES =====

    /** Issue frequency for a semester - returns [issueText, count] pairs ordered by count desc. */
    @Query("SELECT r.issue, COUNT(r) FROM SupportRecord r WHERE r.semester.id = :semId " +
           "GROUP BY r.issue ORDER BY COUNT(r) DESC")
    List<Object[]> countByIssueForSemester(@Param("semId") Long semesterId);

    /** Status breakdown for a semester - returns [status, count] pairs. */
    @Query("SELECT r.status, COUNT(r) FROM SupportRecord r WHERE r.semester.id = :semId GROUP BY r.status")
    List<Object[]> countByStatusForSemester(@Param("semId") Long semesterId);

    /** Total record count for a semester. */
    @Query("SELECT COUNT(r) FROM SupportRecord r WHERE r.semester.id = :semId")
    long countBySemesterId(@Param("semId") Long semesterId);
}
