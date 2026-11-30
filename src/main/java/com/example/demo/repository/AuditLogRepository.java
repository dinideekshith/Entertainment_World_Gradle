package com.example.demo.repository;

import com.example.demo.model.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findTop200ByOrderByCreatedAtDesc();
    List<AuditLog> findByModuleNameOrderByCreatedAtDesc(String moduleName);
    List<AuditLog> findByUserIdOrderByCreatedAtDesc(Long userId);
}
