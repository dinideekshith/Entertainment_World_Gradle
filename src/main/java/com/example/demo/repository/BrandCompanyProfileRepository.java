package com.example.demo.repository;

import com.example.demo.model.BrandCompanyProfile;
import com.example.demo.model.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BrandCompanyProfileRepository extends JpaRepository<BrandCompanyProfile, Long> {
    Optional<BrandCompanyProfile> findByUserAccount(UserAccount userAccount);
}
