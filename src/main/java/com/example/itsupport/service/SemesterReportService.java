package com.example.itsupport.service;

import com.example.itsupport.dto.IssueCountDto;
import com.example.itsupport.dto.StatusCountDto;
import com.example.itsupport.model.RecordStatus;
import com.example.itsupport.repository.SupportRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Aggregation logic for the semester progress report.
 * Statuses are read dynamically from the database via {@link RecordStatusService}.
 */
@Service
@Transactional(readOnly = true)
public class SemesterReportService {

    private final SupportRecordRepository repo;
    private final RecordStatusService statusService;

    public SemesterReportService(SupportRecordRepository repo,
                                  RecordStatusService statusService) {
        this.repo          = repo;
        this.statusService = statusService;
    }

    /** Returns top-N issue types by frequency, limited to 15. */
    public List<IssueCountDto> getIssueFrequency(Long semesterId) {
        return repo.countByIssueForSemester(semesterId).stream()
                .limit(15)
                .map(row -> new IssueCountDto((String) row[0], ((Number) row[1]).longValue()))
                .toList();
    }

    /**
     * Returns status breakdown for the semester using statuses defined in the DB.
     * Every active status is included (with a count of 0 when no records match).
     * Unknown status codes found in records (not in DB) are also appended.
     */
    public List<StatusCountDto> getStatusBreakdown(Long semesterId) {
        // Build ordered map: code -> RecordStatus from DB
        List<RecordStatus> dbStatuses = statusService.findAllActive();
        Map<String, RecordStatus> statusMap = new LinkedHashMap<>();
        for (RecordStatus s : dbStatuses) statusMap.put(s.getCode(), s);

        // Pre-populate counts to 0 for every known status (preserves sort order)
        Map<String, Long> counts = new LinkedHashMap<>();
        for (String code : statusMap.keySet()) counts.put(code, 0L);

        // Fill actual counts from semester records
        repo.countByStatusForSemester(semesterId).forEach(row -> {
            String code  = (String) row[0];
            long   count = ((Number) row[1]).longValue();
            counts.put(code, count); // also captures any unrecognised codes
        });

        return counts.entrySet().stream().map(e -> {
            String code  = e.getKey();
            RecordStatus rs = statusMap.get(code);
            String label   = rs != null ? rs.getLabel()    : code;
            String bg      = rs != null ? rs.getBadgeBg()  : "#e5e7eb";
            String text    = rs != null ? rs.getBadgeText() : "#374151";
            return new StatusCountDto(code, label, e.getValue(), bg, text);
        }).toList();
    }

    /** Total number of records in the semester. */
    public long getTotalCount(Long semesterId) {
        return repo.countBySemesterId(semesterId);
    }
}
