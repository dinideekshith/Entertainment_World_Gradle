package com.example.demo.repository;

import com.example.demo.model.BrandCampaign;
import com.example.demo.model.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BrandCampaignRepository extends JpaRepository<BrandCampaign, Long> {
    List<BrandCampaign> findByBrandOrderByIdDesc(UserAccount brand);
    Optional<BrandCampaign> findByIdAndBrand(Long id, UserAccount brand);
    List<BrandCampaign> findByStatusOrderByIdDesc(String status);
}
