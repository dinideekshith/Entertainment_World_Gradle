package com.example.demo.repository;

import com.example.demo.model.Event;
import com.example.demo.model.EventOpportunity;
import com.example.demo.model.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EventOpportunityRepository extends JpaRepository<EventOpportunity, Long> {
    List<EventOpportunity> findByOrganizerOrderByIdDesc(UserAccount organizer);
    List<EventOpportunity> findByEventAndOrganizerOrderByIdDesc(Event event, UserAccount organizer);
    Optional<EventOpportunity> findByIdAndOrganizer(Long id, UserAccount organizer);
    List<EventOpportunity> findByStatusOrderByIdDesc(String status);
}
