package com.example.demo.repository;

import com.example.demo.model.EventOpportunity;
import com.example.demo.model.EventOpportunityApplication;
import com.example.demo.model.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EventOpportunityApplicationRepository extends JpaRepository<EventOpportunityApplication, Long> {
    List<EventOpportunityApplication> findByOrganizerOrderByIdDesc(UserAccount organizer);
    List<EventOpportunityApplication> findByOpportunityOrderByIdDesc(EventOpportunity opportunity);
    List<EventOpportunityApplication> findByProfessionalOrderByIdDesc(UserAccount professional);
    Optional<EventOpportunityApplication> findByIdAndOrganizer(Long id, UserAccount organizer);
    Optional<EventOpportunityApplication> findByIdAndProfessional(Long id, UserAccount professional);
    boolean existsByOpportunityAndProfessionalAndStatusNot(EventOpportunity opportunity, UserAccount professional, String excludedStatus);
    long countByOpportunity(EventOpportunity opportunity);
}
