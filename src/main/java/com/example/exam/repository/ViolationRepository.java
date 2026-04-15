package com.example.exam.repository;

import com.example.exam.model.ExamResult;
import com.example.exam.model.User;
import com.example.exam.model.Violation;
import com.example.exam.model.ViolationType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ViolationRepository extends JpaRepository<Violation, Long> {
    List<Violation> findByExamResultOrderByTimestampDesc(ExamResult examResult);
    long countByExamResult(ExamResult examResult);
    long countByExamResultAndViolationType(ExamResult examResult, ViolationType violationType);
    List<Violation> findByStudentOrderByTimestampDesc(User student);
}
