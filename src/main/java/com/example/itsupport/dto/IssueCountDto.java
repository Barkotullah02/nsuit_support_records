package com.example.itsupport.dto;

/**
 * Data transfer object for issue frequency data used in semester reports.
 */
public class IssueCountDto {

    private final String label;
    private final long count;

    public IssueCountDto(String label, long count) {
        this.label = label;
        this.count = count;
    }

    public String getLabel() { return label; }
    public long getCount() { return count; }
}
