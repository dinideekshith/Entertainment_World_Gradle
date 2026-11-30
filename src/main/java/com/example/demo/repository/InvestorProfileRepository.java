package com.example.demo.repository;

import com.example.demo.model.InvestorProfile;
import com.example.demo.model.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InvestorProfileRepository extends JpaRepository<InvestorProfile, Long> {
    Optional<InvestorProfile> findByUserAccount(UserAccount userAccount);
    Optional<InvestorProfile> findByUserAccountId(Long userAccountId);
    List<InvestorProfile> findAllByOrderByIdDesc();
}
