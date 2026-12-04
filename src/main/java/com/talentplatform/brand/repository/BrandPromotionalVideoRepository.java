package com.talentplatform.brand.repository;

import com.talentplatform.brand.model.BrandPromotionalVideo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BrandPromotionalVideoRepository extends JpaRepository<BrandPromotionalVideo, Long> {
    List<BrandPromotionalVideo> findByBrandIdOrderByCreatedAtDescIdDesc(Long brandId);
    List<BrandPromotionalVideo> findAllByOrderByCreatedAtDescIdDesc();
}
