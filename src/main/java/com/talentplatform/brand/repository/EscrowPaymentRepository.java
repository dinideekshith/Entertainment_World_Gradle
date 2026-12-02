package com.talentplatform.brand.repository;

import com.talentplatform.brand.enums.EscrowStatus;
import com.talentplatform.brand.model.EscrowPayment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EscrowPaymentRepository extends JpaRepository<EscrowPayment, Long> {
    List<EscrowPayment> findByCampaignId(Long campaignId);
    List<EscrowPayment> findByBrandId(Long brandId);
    Optional<EscrowPayment> findByCampaignIdAndEscrowStatus(Long campaignId, EscrowStatus escrowStatus);
}
