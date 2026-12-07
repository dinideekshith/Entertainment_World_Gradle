package com.talentplatform.brand.repository;

import com.talentplatform.brand.model.WorkspaceAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WorkspaceAuditLogRepository extends JpaRepository<WorkspaceAuditLog, Long> {
    List<WorkspaceAuditLog> findTop100ByBrandIdOrderByCreatedAtDescIdDesc(Long brandId);
    List<WorkspaceAuditLog> findByBrandIdOrderByCreatedAtDescIdDesc(Long brandId);
}
