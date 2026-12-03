package com.example.demo.repository;

import com.example.demo.model.InfluencerPromotionRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InfluencerPromotionRequestRepository extends JpaRepository<InfluencerPromotionRequest, Long> {
    List<InfluencerPromotionRequest> findByCastingCompanyIdOrderByIsBoostedDescIdDesc(Long castingCompanyId);
    List<InfluencerPromotionRequest> findByInfluencerIdOrderByIsBoostedDescIdDesc(Long influencerId);
    Optional<InfluencerPromotionRequest> findByIdAndCastingCompanyId(Long id, Long castingCompanyId);
    Optional<InfluencerPromotionRequest> findByIdAndInfluencerId(Long id, Long influencerId);
}
