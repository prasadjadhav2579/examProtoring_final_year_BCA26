package com.example.exam.controller;

import com.example.exam.model.*;
import com.example.exam.repository.*;
import com.example.exam.service.ProctoringService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/exam")
public class ExamController {

    @Autowired
    private ExamRepository examRepository;

    @Autowired
    private ExamResultRepository examResultRepository;

    @Autowired
    private UserRepository userRepository;


    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private ExamAnswerRepository examAnswerRepository;

    @Autowired
    private ProctoringService proctoringService;

    @GetMapping("/{examId}")
    public String getExamPage(@PathVariable Long examId, Model model) {

        // 1. Get the currently logged-in student
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String currentUsername = authentication.getName(); // This is the email
        User student = userRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new RuntimeException("Student not found"));
        model.addAttribute("student", student);

        // 2. Get the exam
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid exam Id:" + examId));
        model.addAttribute("exam", exam);

        // 3. Get the questions (force-load them)
        List<Question> questions = exam.getQuestions();
        questions.size(); // This forces the collection to load
        model.addAttribute("questions", questions);

        ExamResult examAttempt = proctoringService.initializeAttempt(student, exam);
        model.addAttribute("examAttempt", examAttempt);
        model.addAttribute("warningThreshold", proctoringService.getWarningThreshold());

        return "student/exam_page";
    }

    @PostMapping("/submit")
    public String submitExam(@RequestParam Long examId,
                             @RequestParam Long resultId,
                             @RequestParam(defaultValue = "false") boolean autoSubmitted,
                             @RequestParam(required = false) String submittedReason,
                             @RequestParam Map<String, String> submittedAnswers,
                             RedirectAttributes redirectAttributes) {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String currentUsername = authentication.getName();
        User student = userRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid exam Id:" + examId));

        ExamResult result = proctoringService.finalizeSubmission(
                student,
                resultId,
                exam,
                submittedAnswers,
                autoSubmitted,
                submittedReason
        );

        // Pass data to the result page
        redirectAttributes.addFlashAttribute("score", result.getScoreAchieved());
        redirectAttributes.addFlashAttribute("total", result.getTotalMarks());

        // Pass the result ID for the review button
        redirectAttributes.addFlashAttribute("resultId", result.getId());
        redirectAttributes.addFlashAttribute("submittedReason", result.getSubmittedReason());
        redirectAttributes.addFlashAttribute("warningCount", result.getWarningCount());
        redirectAttributes.addFlashAttribute("autoSubmitted", result.isAutoSubmitted());

        return "redirect:/student/result";
    }
}

