package com.example.demo.repository;

import com.example.demo.model.ProfessionalAvailability;
import com.example.demo.model.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ProfessionalAvailabilityRepository extends JpaRepository<ProfessionalAvailability, Long> {
    List<ProfessionalAvailability> findByUserOrderByAvailableDateAsc(UserAccount user);
    Optional<ProfessionalAvailability> findFirstByUserAndAvailableDateOrderByIdDesc(UserAccount user, LocalDate availableDate);

    default Optional<ProfessionalAvailability> findByUserAndAvailableDate(UserAccount user, LocalDate availableDate) {
        return findFirstByUserAndAvailableDateOrderByIdDesc(user, availableDate);
    }
}
