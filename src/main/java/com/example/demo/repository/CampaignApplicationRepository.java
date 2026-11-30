package com.example.demo.repository;

import com.example.demo.model.BrandCampaign;
import com.example.demo.model.CampaignApplication;
import com.example.demo.model.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CampaignApplicationRepository extends JpaRepository<CampaignApplication, Long> {
    List<CampaignApplication> findByCampaignOrderByIdDesc(BrandCampaign campaign);
    List<CampaignApplication> findByBrandOrderByIdDesc(UserAccount brand);
    List<CampaignApplication> findByProfessionalOrderByIdDesc(UserAccount professional);
    Optional<CampaignApplication> findByIdAndBrand(Long id, UserAccount brand);
    Optional<CampaignApplication> findByIdAndProfessional(Long id, UserAccount professional);
    boolean existsByCampaignAndProfessionalAndStatusNot(BrandCampaign campaign, UserAccount professional, String excludedStatus);
    long countByCampaign(BrandCampaign campaign);
}
