package com.example.demo.repository;

import com.example.demo.model.PartnerWorkReview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface PartnerWorkReviewRepository extends JpaRepository<PartnerWorkReview, Long> {
    List<PartnerWorkReview> findByPartnerUserIdOrderByCreatedAtDescIdDesc(Long partnerUserId);
    List<PartnerWorkReview> findByPartnerUserIdIn(Collection<Long> partnerUserIds);
}
