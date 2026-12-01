package com.example.demo.repository;

import com.example.demo.model.UserAccount;
import com.example.demo.model.VendorCategory;
import com.example.demo.model.VendorListingItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VendorListingItemRepository extends JpaRepository<VendorListingItem, Long> {
    List<VendorListingItem> findByUserAccountOrderByIdDesc(UserAccount userAccount);
    List<VendorListingItem> findByUserAccountAndCategoryKeyOrderByIdDesc(UserAccount userAccount, String categoryKey);
    List<VendorListingItem> findByVendorCategoryAndActiveTrueOrderByIdDesc(VendorCategory vendorCategory);
    Optional<VendorListingItem> findByIdAndUserAccount(Long id, UserAccount userAccount);
    long countByUserAccountAndActiveTrue(UserAccount userAccount);
    long countByVendorCategoryAndActiveTrue(VendorCategory vendorCategory);
}
