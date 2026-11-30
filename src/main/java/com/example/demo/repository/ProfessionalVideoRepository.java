package com.example.demo.repository;

import com.example.demo.model.ProfessionalVideo;
import com.example.demo.model.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProfessionalVideoRepository extends JpaRepository<ProfessionalVideo, Long> {
    List<ProfessionalVideo> findByUserOrderByUploadedAtDescIdDesc(UserAccount user);
    Optional<ProfessionalVideo> findByIdAndUser(Long id, UserAccount user);
    long countByUser(UserAccount user);
}
