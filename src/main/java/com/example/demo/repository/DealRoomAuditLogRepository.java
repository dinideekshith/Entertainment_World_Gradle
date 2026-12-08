package com.example.demo.repository;

import com.example.demo.model.DealRoomAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DealRoomAuditLogRepository extends JpaRepository<DealRoomAuditLog, Long> {
    List<DealRoomAuditLog> findByDealIdOrderByCreatedAtDescIdDesc(Long dealId);
    List<DealRoomAuditLog> findByRequestIdOrderByCreatedAtDescIdDesc(Long requestId);
}
