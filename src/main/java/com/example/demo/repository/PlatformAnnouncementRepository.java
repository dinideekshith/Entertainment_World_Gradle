package com.example.demo.repository;

import com.example.demo.model.PlatformAnnouncement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlatformAnnouncementRepository extends JpaRepository<PlatformAnnouncement, Long> {
    List<PlatformAnnouncement> findByActiveTrueOrderByCreatedAtDescIdDesc();
    List<PlatformAnnouncement> findAllByOrderByCreatedAtDescIdDesc();
}
