package com.example.demo.repository;

import com.example.demo.model.UserAccount;
import com.example.demo.model.VendorCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VendorCategoryRepository extends JpaRepository<VendorCategory, Long> {
    List<VendorCategory> findByUserAccountOrderByIdAsc(UserAccount userAccount);
    List<VendorCategory> findByUserAccountAndActiveTrueOrderByIdAsc(UserAccount userAccount);
    Optional<VendorCategory> findByIdAndUserAccount(Long id, UserAccount userAccount);
    Optional<VendorCategory> findByUserAccountAndCategoryKey(UserAccount userAccount, String categoryKey);
    boolean existsByUserAccountAndCategoryKey(UserAccount userAccount, String categoryKey);
    long countByUserAccountAndActiveTrue(UserAccount userAccount);
}
