package com.example.exam.model;

import jakarta.persistence.*;

@Entity
@Table(name = "feedback_reports")
public class FeedbackReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exam_result_id", unique = true)
    private ExamResult examResult;

    @Column(name = "total_warnings", nullable = false)
    private int totalWarnings;

    @Column(name = "face_not_visible_count", nullable = false)
    private int faceNotVisibleCount;

    @Column(name = "eyes_not_visible_count", nullable = false)
    private int eyesNotVisibleCount;

    @Column(name = "multiple_faces_count", nullable = false)
    private int multipleFacesCount;

    @Column(name = "looking_away_count", nullable = false)
    private int lookingAwayCount;

    @Column(name = "tab_switch_count", nullable = false)
    private int tabSwitchCount;

    @Column(name = "window_blur_count", nullable = false)
    private int windowBlurCount;

    @Column(name = "suspicious_movement_count", nullable = false)
    private int suspiciousMovementCount;

    @Column(name = "screenshots_captured", nullable = false)
    private int screenshotsCaptured;

    @Column(name = "submitted_reason", length = 255)
    private String submittedReason;

    @Column(name = "performance_feedback_summary", length = 800)
    private String performanceFeedbackSummary;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public ExamResult getExamResult() {
        return examResult;
    }

    public void setExamResult(ExamResult examResult) {
        this.examResult = examResult;
    }

    public int getTotalWarnings() {
        return totalWarnings;
    }

    public void setTotalWarnings(int totalWarnings) {
        this.totalWarnings = totalWarnings;
    }

    public int getFaceNotVisibleCount() {
        return faceNotVisibleCount;
    }

    public void setFaceNotVisibleCount(int faceNotVisibleCount) {
        this.faceNotVisibleCount = faceNotVisibleCount;
    }

    public int getEyesNotVisibleCount() {
        return eyesNotVisibleCount;
    }

    public void setEyesNotVisibleCount(int eyesNotVisibleCount) {
        this.eyesNotVisibleCount = eyesNotVisibleCount;
    }

    public int getMultipleFacesCount() {
        return multipleFacesCount;
    }

    public void setMultipleFacesCount(int multipleFacesCount) {
        this.multipleFacesCount = multipleFacesCount;
    }

    public int getLookingAwayCount() {
        return lookingAwayCount;
    }

    public void setLookingAwayCount(int lookingAwayCount) {
        this.lookingAwayCount = lookingAwayCount;
    }

    public int getTabSwitchCount() {
        return tabSwitchCount;
    }

    public void setTabSwitchCount(int tabSwitchCount) {
        this.tabSwitchCount = tabSwitchCount;
    }

    public int getWindowBlurCount() {
        return windowBlurCount;
    }

    public void setWindowBlurCount(int windowBlurCount) {
        this.windowBlurCount = windowBlurCount;
    }

    public int getSuspiciousMovementCount() {
        return suspiciousMovementCount;
    }

    public void setSuspiciousMovementCount(int suspiciousMovementCount) {
        this.suspiciousMovementCount = suspiciousMovementCount;
    }

    public int getScreenshotsCaptured() {
        return screenshotsCaptured;
    }

    public void setScreenshotsCaptured(int screenshotsCaptured) {
        this.screenshotsCaptured = screenshotsCaptured;
    }

    public String getSubmittedReason() {
        return submittedReason;
    }

    public void setSubmittedReason(String submittedReason) {
        this.submittedReason = submittedReason;
    }

    public String getPerformanceFeedbackSummary() {
        return performanceFeedbackSummary;
    }

    public void setPerformanceFeedbackSummary(String performanceFeedbackSummary) {
        this.performanceFeedbackSummary = performanceFeedbackSummary;
    }
}
