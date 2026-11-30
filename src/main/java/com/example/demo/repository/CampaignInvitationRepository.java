package com.example.demo.repository;

import com.example.demo.model.BrandCampaign;
import com.example.demo.model.CampaignInvitation;
import com.example.demo.model.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CampaignInvitationRepository extends JpaRepository<CampaignInvitation, Long> {
    List<CampaignInvitation> findByCampaignOrderByIdDesc(BrandCampaign campaign);
    List<CampaignInvitation> findByBrandOrderByIdDesc(UserAccount brand);
    List<CampaignInvitation> findByProfessionalOrderByIdDesc(UserAccount professional);
    Optional<CampaignInvitation> findByIdAndBrand(Long id, UserAccount brand);
    Optional<CampaignInvitation> findByIdAndProfessional(Long id, UserAccount professional);
    boolean existsByCampaignAndProfessionalAndStatusIn(BrandCampaign campaign, UserAccount professional, Collection<String> statuses);
}
