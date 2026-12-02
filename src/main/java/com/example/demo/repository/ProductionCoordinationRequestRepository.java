package com.example.demo.repository;

import com.example.demo.model.ProductionCoordinationRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ProductionCoordinationRequestRepository extends JpaRepository<ProductionCoordinationRequest, Long> {
    List<ProductionCoordinationRequest> findByCompanyIdOrderByCreatedAtDescIdDesc(Long companyId);
    List<ProductionCoordinationRequest> findByEventManagerIdOrderByCreatedAtDescIdDesc(Long eventManagerUserId);
    List<ProductionCoordinationRequest> findByProjectIdOrderByCreatedAtDescIdDesc(Long projectId);
    Optional<ProductionCoordinationRequest> findByIdAndCompanyId(Long id, Long companyId);
    Optional<ProductionCoordinationRequest> findByIdAndEventManagerId(Long id, Long eventManagerUserId);
    long countByCompanyIdAndStatusIgnoreCase(Long companyId, String status);
}
