package com.example.demo.repository;

import com.example.demo.model.ProductionCoordinationMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductionCoordinationMessageRepository extends JpaRepository<ProductionCoordinationMessage, Long> {
    List<ProductionCoordinationMessage> findByRequestIdOrderBySentAtAscIdAsc(Long requestId);
    void deleteByRequestId(Long requestId);
}
