package com.talentplatform.brand.repository;

import com.talentplatform.brand.model.ProductSeedingShipment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductSeedingShipmentRepository extends JpaRepository<ProductSeedingShipment, Long> {

    List<ProductSeedingShipment> findByBrandIdOrderByUpdatedAtDesc(Long brandId);

    Optional<ProductSeedingShipment> findByIdAndBrandId(Long id, Long brandId);

    Optional<ProductSeedingShipment> findByContractId(Long contractId);

    Optional<ProductSeedingShipment> findByInvitationId(Long invitationId);

    List<ProductSeedingShipment> findByCampaignIdOrderByUpdatedAtDesc(Long campaignId);

    List<ProductSeedingShipment> findByProfessionalUserIdOrderByUpdatedAtDesc(Long userId);

    List<ProductSeedingShipment> findByProfessionalEmailIgnoreCaseOrderByUpdatedAtDesc(String email);
}
