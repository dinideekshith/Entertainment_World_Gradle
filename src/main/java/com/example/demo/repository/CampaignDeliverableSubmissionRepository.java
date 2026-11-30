package com.example.demo.repository;

import com.example.demo.model.CampaignDeliverable;
import com.example.demo.model.CampaignDeliverableSubmission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CampaignDeliverableSubmissionRepository extends JpaRepository<CampaignDeliverableSubmission, Long> {
    List<CampaignDeliverableSubmission> findByDeliverableOrderByVersionNumberDesc(CampaignDeliverable deliverable);
}
