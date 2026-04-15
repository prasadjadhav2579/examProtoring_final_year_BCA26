package com.example.exam.dto;

import java.util.ArrayList;
import java.util.List;

public class ProctoringResponse {
    private boolean success;
    private boolean autoSubmit;
    private int warningCount;
    private String submittedReason;
    private List<String> violations = new ArrayList<>();

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public boolean isAutoSubmit() {
        return autoSubmit;
    }

    public void setAutoSubmit(boolean autoSubmit) {
        this.autoSubmit = autoSubmit;
    }

    public int getWarningCount() {
        return warningCount;
    }

    public void setWarningCount(int warningCount) {
        this.warningCount = warningCount;
    }

    public String getSubmittedReason() {
        return submittedReason;
    }

    public void setSubmittedReason(String submittedReason) {
        this.submittedReason = submittedReason;
    }

    public List<String> getViolations() {
        return violations;
    }

    public void setViolations(List<String> violations) {
        this.violations = violations;
    }
}
