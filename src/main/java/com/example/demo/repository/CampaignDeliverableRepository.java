package com.example.demo.repository;

import com.example.demo.model.BrandCampaign;
import com.example.demo.model.CampaignDeliverable;
import com.example.demo.model.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CampaignDeliverableRepository extends JpaRepository<CampaignDeliverable, Long> {
    List<CampaignDeliverable> findByCampaignOrderByIdDesc(BrandCampaign campaign);
    List<CampaignDeliverable> findByBrandOrderByIdDesc(UserAccount brand);
    List<CampaignDeliverable> findByProfessionalOrderByIdDesc(UserAccount professional);
    Optional<CampaignDeliverable> findByIdAndBrand(Long id, UserAccount brand);
    Optional<CampaignDeliverable> findByIdAndProfessional(Long id, UserAccount professional);
    long countByCampaign(BrandCampaign campaign);
}
