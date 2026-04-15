package com.example.exam.service;

import com.example.exam.dto.ProctoringResponse;
import com.example.exam.model.*;
import com.example.exam.repository.*;
import org.opencv.core.Mat;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ProctoringService {

    private final ExamResultRepository examResultRepository;
    private final ViolationRepository violationRepository;
    private final ProctoringScreenshotRepository screenshotRepository;
    private final FeedbackReportRepository feedbackReportRepository;
    private final ExamAnswerRepository examAnswerRepository;
    private final FileStorageService fileStorageService;
    private final OpenCvMonitoringService openCvMonitoringService;

    @Value("${proctoring.warning-threshold}")
    private int warningThreshold;

    @Value("${proctoring.look-away-seconds}")
    private int lookAwaySeconds;

    private final Map<Long, MonitoringState> monitoringStates = new ConcurrentHashMap<>();

    public ProctoringService(ExamResultRepository examResultRepository,
                             ViolationRepository violationRepository,
                             ProctoringScreenshotRepository screenshotRepository,
                             FeedbackReportRepository feedbackReportRepository,
                             ExamAnswerRepository examAnswerRepository,
                             FileStorageService fileStorageService,
                             OpenCvMonitoringService openCvMonitoringService) {
        this.examResultRepository = examResultRepository;
        this.violationRepository = violationRepository;
        this.screenshotRepository = screenshotRepository;
        this.feedbackReportRepository = feedbackReportRepository;
        this.examAnswerRepository = examAnswerRepository;
        this.fileStorageService = fileStorageService;
        this.openCvMonitoringService = openCvMonitoringService;
    }

    @Transactional
    public ExamResult initializeAttempt(User student, Exam exam) {
        Optional<ExamResult> existing = examResultRepository
                .findTopByStudentAndExamAndStatusOrderByStartedAtDesc(student, exam, ExamStatus.IN_PROGRESS);
        if (existing.isPresent()) {
            monitoringStates.putIfAbsent(existing.get().getId(), new MonitoringState());
            return existing.get();
        }

        ExamResult result = new ExamResult();
        result.setStudent(student);
        result.setExam(exam);
        result.setStartedAt(LocalDateTime.now());
        result.setStatus(ExamStatus.IN_PROGRESS);
        result.setSubmittedReason("Exam is currently in progress.");
        ExamResult savedResult = examResultRepository.save(result);
        monitoringStates.put(savedResult.getId(), new MonitoringState());
        return savedResult;
    }

    @Transactional
    public ProctoringResponse analyzeFrame(User student, Long resultId, String imageData) {
        ExamResult result = getOwnedInProgressResult(student, resultId);
        MonitoringState state = monitoringStates.computeIfAbsent(resultId, key -> new MonitoringState());

        OpenCvMonitoringService.FrameSignal signal = openCvMonitoringService.analyze(imageData, state.previousGrayFrame);
        if (signal.getUpdatedGrayFrame() != null) {
            state.previousGrayFrame = signal.getUpdatedGrayFrame();
        }

        List<String> loggedViolations = new ArrayList<>();
        System.out.println("Frame analysis - detected violations: " + signal.getDetectedViolations().size());
        for (ViolationType violationType : signal.getDetectedViolations()) {
            System.out.println("Violation detected: " + violationType);
            if (shouldLogViolation(state, violationType)) {
                System.out.println("Logging violation: " + violationType);
                registerViolation(result, violationType, imageData, null);
                loggedViolations.add(violationType.name());
            } else {
                System.out.println("Violation " + violationType + " skipped due to cooldown");
            }
        }

        if (signal.isLookingAwayCandidate()) {
            if (state.lookingAwaySince == null) {
                state.lookingAwaySince = LocalDateTime.now();
            } else if (Duration.between(state.lookingAwaySince, LocalDateTime.now()).getSeconds() >= lookAwaySeconds
                    && shouldLogViolation(state, ViolationType.LOOKING_AWAY)) {
                registerViolation(result, ViolationType.LOOKING_AWAY, imageData,
                        "Student was not looking at the screen for more than " + lookAwaySeconds + " seconds.");
                loggedViolations.add(ViolationType.LOOKING_AWAY.name());
                state.lookingAwaySince = LocalDateTime.now();
            }
        } else {
            state.lookingAwaySince = null;
        }

        return toResponse(result, loggedViolations);
    }

    @Transactional
    public ProctoringResponse registerBrowserViolation(User student, Long resultId, ViolationType violationType, String imageData, String details) {
        ExamResult result = getOwnedInProgressResult(student, resultId);
        registerViolation(result, violationType, imageData, details);
        return toResponse(result, List.of(violationType.name()));
    }

    @Transactional
    public ExamResult finalizeSubmission(User student,
                                         Long resultId,
                                         Exam exam,
                                         Map<String, String> submittedAnswers,
                                         boolean autoSubmitted,
                                         String submittedReason) {
        ExamResult result = getOwnedResult(student, resultId);
        examAnswerRepository.deleteByExamResult(result);
        result.getAnswers().clear();

        int totalMarks = 0;
        int scoreAchieved = 0;
        for (Question question : exam.getQuestions()) {
            totalMarks += question.getMarks();
            String answerKey = "q_" + question.getId();
            int selectedOption = parseSelectedOption(submittedAnswers.get(answerKey));
            if (selectedOption == question.getCorrectAnswer()) {
                scoreAchieved += question.getMarks();
            }
            ExamAnswer examAnswer = new ExamAnswer(result, question, selectedOption);
            examAnswerRepository.save(examAnswer);
            result.addAnswer(examAnswer);
        }

        result.setScoreAchieved(scoreAchieved);
        result.setTotalMarks(totalMarks);
        result.setWarningCount((int) violationRepository.countByExamResult(result));
        result.setSubmissionTime(LocalDateTime.now());
        result.setAutoSubmitted(autoSubmitted);
        result.setSubmittedReason(resolveSubmittedReason(result, autoSubmitted, submittedReason));
        result.setStatus(autoSubmitted ? ExamStatus.AUTO_SUBMITTED : ExamStatus.SUBMITTED);

        ExamResult saved = examResultRepository.save(result);
        buildFeedbackReport(saved);
        monitoringStates.remove(resultId);
        return saved;
    }

    @Transactional
    public FeedbackReport buildFeedbackReport(ExamResult result) {
        FeedbackReport report = feedbackReportRepository.findByExamResult(result).orElseGet(FeedbackReport::new);
        report.setExamResult(result);
        report.setTotalWarnings((int) violationRepository.countByExamResult(result));
        report.setFaceNotVisibleCount((int) violationRepository.countByExamResultAndViolationType(result, ViolationType.FACE_NOT_VISIBLE));
        report.setEyesNotVisibleCount((int) violationRepository.countByExamResultAndViolationType(result, ViolationType.EYES_NOT_VISIBLE));
        report.setMultipleFacesCount((int) violationRepository.countByExamResultAndViolationType(result, ViolationType.MULTIPLE_FACES));
        report.setLookingAwayCount((int) violationRepository.countByExamResultAndViolationType(result, ViolationType.LOOKING_AWAY));
        report.setTabSwitchCount((int) violationRepository.countByExamResultAndViolationType(result, ViolationType.TAB_SWITCH));
        report.setWindowBlurCount((int) violationRepository.countByExamResultAndViolationType(result, ViolationType.WINDOW_BLUR));
        report.setSuspiciousMovementCount((int) violationRepository.countByExamResultAndViolationType(result, ViolationType.SUSPICIOUS_MOVEMENT));
        report.setScreenshotsCaptured((int) screenshotRepository.countByExamResult(result));
        report.setSubmittedReason(result.getSubmittedReason());
        report.setPerformanceFeedbackSummary(buildSummary(report, result));
        FeedbackReport savedReport = feedbackReportRepository.save(report);
        result.setFeedbackReport(savedReport);
        return savedReport;
    }

    public List<Violation> getViolations(ExamResult result) {
        return violationRepository.findByExamResultOrderByTimestampDesc(result);
    }

    public List<ProctoringScreenshot> getScreenshots(ExamResult result) {
        return screenshotRepository.findByExamResultOrderByCapturedAtDesc(result);
    }

    public int getWarningThreshold() {
        return warningThreshold;
    }

    private int parseSelectedOption(String rawValue) {
        if (rawValue == null) {
            return 0;
        }
        try {
            return Integer.parseInt(rawValue);
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private String resolveSubmittedReason(ExamResult result, boolean autoSubmitted, String submittedReason) {
        if (submittedReason != null && !submittedReason.isBlank()) {
            return submittedReason;
        }
        if (autoSubmitted || result.getWarningCount() >= warningThreshold) {
            return "Exam auto-submitted after reaching " + warningThreshold + " warnings.";
        }
        return "Submitted by student.";
    }

    private String buildSummary(FeedbackReport report, ExamResult result) {
        String reason = result.getSubmittedReason() != null ? result.getSubmittedReason() : "Submitted by student.";
        return "Student switched tabs " + report.getTabSwitchCount() + " times, looked away "
                + report.getLookingAwayCount() + " times, and total warnings = "
                + report.getTotalWarnings() + ". " + reason;
    }

    private boolean shouldLogViolation(MonitoringState state, ViolationType violationType) {
        LocalDateTime lastLoggedAt = state.lastLoggedAt.get(violationType);
        if (lastLoggedAt == null || Duration.between(lastLoggedAt, LocalDateTime.now()).getSeconds() >= 4) {
            state.lastLoggedAt.put(violationType, LocalDateTime.now());
            return true;
        }
        return false;
    }

    private void registerViolation(ExamResult result, ViolationType violationType, String imageData, String details) {
        String screenshotPath = fileStorageService.saveBase64Image(
                imageData,
                "proctor-" + result.getStudent().getId() + "-" + result.getExam().getId()
        );

        if (screenshotPath != null) {
            ProctoringScreenshot screenshot = new ProctoringScreenshot();
            screenshot.setStudent(result.getStudent());
            screenshot.setExam(result.getExam());
            screenshot.setExamResult(result);
            screenshot.setViolationType(violationType);
            screenshot.setFilePath(screenshotPath);
            screenshot.setCapturedAt(LocalDateTime.now());
            screenshotRepository.save(screenshot);
            result.addScreenshot(screenshot);
        }

        Violation violation = new Violation();
        violation.setStudent(result.getStudent());
        violation.setExam(result.getExam());
        violation.setExamResult(result);
        violation.setViolationType(violationType);
        violation.setTimestamp(LocalDateTime.now());
        violation.setScreenshotPath(screenshotPath);
        violation.setWarningCount((int) violationRepository.countByExamResult(result) + 1);
        violation.setDetails(details);
        violationRepository.save(violation);

        result.addViolation(violation);
        result.setWarningCount(violation.getWarningCount());
        examResultRepository.save(result);
    }

    private ProctoringResponse toResponse(ExamResult result, List<String> loggedViolations) {
        ProctoringResponse response = new ProctoringResponse();
        response.setSuccess(true);
        response.setViolations(loggedViolations);
        response.setWarningCount(result.getWarningCount());
        boolean autoSubmit = result.getWarningCount() >= warningThreshold;
        response.setAutoSubmit(autoSubmit);
        if (autoSubmit) {
            response.setSubmittedReason("Exam auto-submitted after reaching " + warningThreshold + " warnings.");
        }
        return response;
    }

    private ExamResult getOwnedInProgressResult(User student, Long resultId) {
        ExamResult result = getOwnedResult(student, resultId);
        if (result.getStatus() != ExamStatus.IN_PROGRESS) {
            throw new IllegalStateException("This exam attempt is already closed.");
        }
        return result;
    }

    private ExamResult getOwnedResult(User student, Long resultId) {
        ExamResult result = examResultRepository.findById(resultId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid exam result id: " + resultId));
        if (!Objects.equals(result.getStudent().getId(), student.getId())) {
            throw new IllegalArgumentException("You do not have access to this exam attempt.");
        }
        return result;
    }

    private static class MonitoringState {
        private final Map<ViolationType, LocalDateTime> lastLoggedAt = new EnumMap<>(ViolationType.class);
        private LocalDateTime lookingAwaySince;
        private Mat previousGrayFrame;
    }
}
