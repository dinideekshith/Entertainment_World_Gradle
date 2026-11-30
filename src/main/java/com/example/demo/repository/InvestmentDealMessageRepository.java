package com.example.demo.repository;

import com.example.demo.model.InvestmentDealMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InvestmentDealMessageRepository extends JpaRepository<InvestmentDealMessage, Long> {
    List<InvestmentDealMessage> findByDealIdOrderByIdAsc(Long dealId);
}
