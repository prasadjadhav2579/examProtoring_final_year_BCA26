package com.example.exam.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "exam_results")
public class ExamResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne
    @JoinColumn(name = "exam_id", nullable = false)
    private Exam exam;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ExamStatus status = ExamStatus.IN_PROGRESS;

    private int scoreAchieved;
    private int totalMarks;
    private boolean autoSubmitted;
    private int warningCount;
    private LocalDateTime startedAt;
    private LocalDateTime submissionTime;

    @Column(length = 255)
    private String submittedReason;

    @OneToMany(mappedBy = "examResult", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<ExamAnswer> answers = new ArrayList<>();

    @OneToMany(mappedBy = "examResult", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Violation> violations = new ArrayList<>();

    @OneToMany(mappedBy = "examResult", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<ProctoringScreenshot> screenshots = new ArrayList<>();

    @OneToOne(mappedBy = "examResult", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private FeedbackReport feedbackReport;

    // --- Getters and Setters ---

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getStudent() { return student; }
    public void setStudent(User student) { this.student = student; }
    public Exam getExam() { return exam; }
    public void setExam(Exam exam) { this.exam = exam; }
    public ExamStatus getStatus() { return status; }
    public void setStatus(ExamStatus status) { this.status = status; }
    public int getScoreAchieved() { return scoreAchieved; }
    public void setScoreAchieved(int scoreAchieved) { this.scoreAchieved = scoreAchieved; }
    public int getTotalMarks() { return totalMarks; }
    public void setTotalMarks(int totalMarks) { this.totalMarks = totalMarks; }
    public boolean isAutoSubmitted() { return autoSubmitted; }
    public void setAutoSubmitted(boolean autoSubmitted) { this.autoSubmitted = autoSubmitted; }
    public int getWarningCount() { return warningCount; }
    public void setWarningCount(int warningCount) { this.warningCount = warningCount; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }
    public LocalDateTime getSubmissionTime() { return submissionTime; }
    public void setSubmissionTime(LocalDateTime submissionTime) { this.submissionTime = submissionTime; }
    public String getSubmittedReason() { return submittedReason; }
    public void setSubmittedReason(String submittedReason) { this.submittedReason = submittedReason; }

    public List<ExamAnswer> getAnswers() { return answers; }
    public void setAnswers(List<ExamAnswer> answers) { this.answers = answers; }
    public List<Violation> getViolations() { return violations; }
    public void setViolations(List<Violation> violations) { this.violations = violations; }
    public List<ProctoringScreenshot> getScreenshots() { return screenshots; }
    public void setScreenshots(List<ProctoringScreenshot> screenshots) { this.screenshots = screenshots; }
    public FeedbackReport getFeedbackReport() { return feedbackReport; }
    public void setFeedbackReport(FeedbackReport feedbackReport) { this.feedbackReport = feedbackReport; }

    public void addAnswer(ExamAnswer answer) {
        answers.add(answer);
        answer.setExamResult(this);
    }

    public void addViolation(Violation violation) {
        violations.add(violation);
        violation.setExamResult(this);
    }

    public void addScreenshot(ProctoringScreenshot screenshot) {
        screenshots.add(screenshot);
        screenshot.setExamResult(this);
    }
}

