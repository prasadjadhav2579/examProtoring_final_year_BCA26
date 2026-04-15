package com.example.exam.repository;

import com.example.exam.model.Exam;
import com.example.exam.model.ExamStatus;
import com.example.exam.model.ExamResult;
import com.example.exam.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamResultRepository extends JpaRepository<ExamResult, Long> {

    List<ExamResult> findByExam(Exam exam);
    @Transactional
    void deleteByStudent_Id(Long studentId);

    List<ExamResult> findByStudent(User student);
    List<ExamResult> findByStudentOrderBySubmissionTimeDesc(User student);
    List<ExamResult> findTop5ByOrderBySubmissionTimeDesc();
    List<ExamResult> findByStatusOrderBySubmissionTimeDesc(ExamStatus status);
    Optional<ExamResult> findTopByStudentAndExamAndStatusOrderByStartedAtDesc(User student, Exam exam, ExamStatus status);
    List<ExamResult> findByStudent_FullNameContainingIgnoreCaseOrStudent_UsernameContainingIgnoreCaseOrderBySubmissionTimeDesc(String fullName, String username);

    @Transactional
    void deleteByStudent(User student);
}

