package com.example.exam.repository;

import com.example.exam.model.ExamResult;
import com.example.exam.model.FeedbackReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FeedbackReportRepository extends JpaRepository<FeedbackReport, Long> {
    Optional<FeedbackReport> findByExamResult(ExamResult examResult);
}
