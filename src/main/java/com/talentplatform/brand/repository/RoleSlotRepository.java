package com.talentplatform.brand.repository;

import com.talentplatform.brand.enums.RoleSlotStatus;
import com.talentplatform.brand.model.RoleSlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RoleSlotRepository extends JpaRepository<RoleSlot, Long> {
    List<RoleSlot> findByCampaignId(Long campaignId);
    List<RoleSlot> findByCampaignIdAndStatus(Long campaignId, RoleSlotStatus status);
}
