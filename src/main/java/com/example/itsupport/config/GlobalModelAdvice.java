package com.example.itsupport.config;

import com.example.itsupport.model.RecordStatus;
import com.example.itsupport.service.RecordStatusService;
import com.example.itsupport.service.SemesterService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Adds globally useful model attributes to every controller's model.
 */
@ControllerAdvice
public class GlobalModelAdvice {

    private final RecordStatusService statusService;
    private final SemesterService semesterService;

    public GlobalModelAdvice(RecordStatusService statusService, SemesterService semesterService) {
        this.statusService = statusService;
        this.semesterService = semesterService;
    }

    /** Makes the current request URI available for sidebar active-link highlighting. */
    @ModelAttribute("currentUri")
    public String currentUri(HttpServletRequest request) {
        return request.getRequestURI();
    }

    /**
     * Makes a Map<String,RecordStatus> available as ${statusMap} in every template.
     * Keys are status codes (e.g. "OPEN"). Used by badge renderers.
     */
    @ModelAttribute("statusMap")
    public Map<String, RecordStatus> statusMap() {
        Map<String, RecordStatus> map = new LinkedHashMap<>();
        statusService.findAllActive().forEach(s -> map.put(s.getCode(), s));
        return map;
    }

    /** Injects the currently active semester into every template as ${currentSemester}. */
    @ModelAttribute("currentSemester")
    public com.example.itsupport.model.Semester currentSemester() {
        return semesterService.findActive().orElse(null);
    }
}
