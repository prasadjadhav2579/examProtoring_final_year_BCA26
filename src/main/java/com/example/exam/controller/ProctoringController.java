package com.example.exam.controller;

import com.example.exam.dto.BrowserViolationRequest;
import com.example.exam.dto.FrameAnalysisRequest;
import com.example.exam.dto.ProctoringResponse;
import com.example.exam.model.User;
import com.example.exam.model.ViolationType;
import com.example.exam.repository.UserRepository;
import com.example.exam.service.ProctoringService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/proctor")
public class ProctoringController {

    private final ProctoringService proctoringService;
    private final UserRepository userRepository;

    public ProctoringController(ProctoringService proctoringService, UserRepository userRepository) {
        this.proctoringService = proctoringService;
        this.userRepository = userRepository;
    }

    @PostMapping("/{resultId}/frame")
    public ResponseEntity<ProctoringResponse> analyzeFrame(@PathVariable Long resultId,
                                                           @RequestBody FrameAnalysisRequest request) {
        User student = getAuthenticatedUser();
        return ResponseEntity.ok(proctoringService.analyzeFrame(student, resultId, request.getImageData()));
    }

    @PostMapping("/{resultId}/browser-violation")
    public ResponseEntity<ProctoringResponse> registerBrowserViolation(@PathVariable Long resultId,
                                                                       @RequestBody BrowserViolationRequest request) {
        User student = getAuthenticatedUser();
        ViolationType violationType = ViolationType.valueOf(request.getViolationType());
        return ResponseEntity.ok(
                proctoringService.registerBrowserViolation(
                        student,
                        resultId,
                        violationType,
                        request.getImageData(),
                        request.getDetails()
                )
        );
    }

    private User getAuthenticatedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("Authenticated student not found."));
    }
}
