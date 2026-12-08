package com.example.demo.repository;

import com.example.demo.model.DealQaMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DealQaMessageRepository extends JpaRepository<DealQaMessage, Long> {
    List<DealQaMessage> findByDealIdOrderByCreatedAtAscIdAsc(Long dealId);
    List<DealQaMessage> findByRequestIdOrderByCreatedAtAscIdAsc(Long requestId);
}
