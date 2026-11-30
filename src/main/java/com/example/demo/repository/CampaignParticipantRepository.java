package com.example.demo.repository;

import com.example.demo.model.BrandCampaign;
import com.example.demo.model.CampaignParticipant;
import com.example.demo.model.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CampaignParticipantRepository extends JpaRepository<CampaignParticipant, Long> {
    List<CampaignParticipant> findByCampaignOrderByIdDesc(BrandCampaign campaign);
    List<CampaignParticipant> findByBrandOrderByIdDesc(UserAccount brand);
    List<CampaignParticipant> findByProfessionalOrderByIdDesc(UserAccount professional);
    Optional<CampaignParticipant> findByCampaignAndProfessional(BrandCampaign campaign, UserAccount professional);
    boolean existsByCampaignAndProfessionalAndStatusNot(BrandCampaign campaign, UserAccount professional, String excludedStatus);
    long countByCampaign(BrandCampaign campaign);
}
