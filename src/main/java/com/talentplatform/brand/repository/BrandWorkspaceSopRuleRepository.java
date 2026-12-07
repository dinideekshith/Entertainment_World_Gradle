package com.talentplatform.brand.repository;

import com.talentplatform.brand.model.BrandWorkspaceSopRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BrandWorkspaceSopRuleRepository extends JpaRepository<BrandWorkspaceSopRule, Long> {
    Optional<BrandWorkspaceSopRule> findByBrandId(Long brandId);
}
