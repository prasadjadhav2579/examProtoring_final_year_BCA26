package com.example.exam.repository;

import com.example.exam.model.ExamResult;
import com.example.exam.model.ProctoringScreenshot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProctoringScreenshotRepository extends JpaRepository<ProctoringScreenshot, Long> {
    List<ProctoringScreenshot> findByExamResultOrderByCapturedAtDesc(ExamResult examResult);
    long countByExamResult(ExamResult examResult);
}
