package com.example.demo.repository;

import com.example.demo.model.EmailOtpVerification;
import com.example.demo.model.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface EmailOtpVerificationRepository extends JpaRepository<EmailOtpVerification, Long> {

    Optional<EmailOtpVerification> findFirstByEmailAndRoleAndInvalidatedFalseAndUsedFalseOrderByIdDesc(
            String email, UserRole role);

    List<EmailOtpVerification> findByEmailAndRoleAndInvalidatedFalseAndUsedFalse(String email, UserRole role);

    long countByEmailAndRoleAndCreatedAtAfter(String email, UserRole role, LocalDateTime since);
}
