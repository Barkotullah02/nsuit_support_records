package com.example.itsupport.dto;

/**
 * Data transfer object for status breakdown data used in semester reports.
 */
public class StatusCountDto {

    private final String status;  // e.g. "OPEN"
    private final String label;   // e.g. "Open"
    private final long count;
    private final String badgeBg;   // CSS background colour
    private final String badgeText; // CSS text colour

    public StatusCountDto(String status, String label, long count, String badgeBg, String badgeText) {
        this.status    = status;
        this.label     = label;
        this.count     = count;
        this.badgeBg   = badgeBg;
        this.badgeText = badgeText;
    }

    public String getStatus()    { return status; }
    public String getLabel()     { return label; }
    public long   getCount()     { return count; }
    public String getBadgeBg()   { return badgeBg; }
    public String getBadgeText() { return badgeText; }
}
