package com.example.demo.repository;

import com.example.demo.model.PromotionCampaign;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PromotionCampaignRepository extends JpaRepository<PromotionCampaign, Long> {
    List<PromotionCampaign> findByCastingCompanyIdOrderByIdDesc(Long castingCompanyId);
    Optional<PromotionCampaign> findByIdAndCastingCompanyId(Long id, Long castingCompanyId);
}
