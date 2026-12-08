package com.talentplatform.brand.repository;

import com.talentplatform.brand.model.BrandCreatorDispute;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BrandCreatorDisputeRepository extends JpaRepository<BrandCreatorDispute, Long> {

    List<BrandCreatorDispute> findByBrandIdOrderByUpdatedAtDesc(Long brandId);

    Optional<BrandCreatorDispute> findByIdAndBrandId(Long id, Long brandId);

    List<BrandCreatorDispute> findByProfessionalUserIdOrderByUpdatedAtDesc(Long userId);

    List<BrandCreatorDispute> findByProfessionalEmailIgnoreCaseOrderByUpdatedAtDesc(String email);

    List<BrandCreatorDispute> findAllByOrderByUpdatedAtDesc();

    List<BrandCreatorDispute> findByContractIdOrderByUpdatedAtDesc(Long contractId);

    List<BrandCreatorDispute> findByCampaignIdOrderByUpdatedAtDesc(Long campaignId);

    List<BrandCreatorDispute> findByContractIdAndStatusIn(Long contractId, List<String> statuses);

    List<BrandCreatorDispute> findByCampaignIdAndStatusIn(Long campaignId, List<String> statuses);

    List<BrandCreatorDispute> findByDirectContractIdAndStatusIn(Long directContractId, List<String> statuses);

    long countByStatusIn(List<String> statuses);
}
