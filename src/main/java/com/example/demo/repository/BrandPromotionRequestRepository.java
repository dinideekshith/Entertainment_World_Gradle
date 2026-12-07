package com.example.demo.repository;

import com.example.demo.model.BrandPromotionRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BrandPromotionRequestRepository extends JpaRepository<BrandPromotionRequest, Long> {
    List<BrandPromotionRequest> findByBrandIdOrderByIsBoostedDescIdDesc(Long brandId);
    List<BrandPromotionRequest> findByInfluencerIdOrderByIsBoostedDescIdDesc(Long influencerId);
    List<BrandPromotionRequest> findByTalentProfileIdOrderByIsBoostedDescIdDesc(Long talentProfileId);
    Optional<BrandPromotionRequest> findByIdAndBrandId(Long id, Long brandId);
}
