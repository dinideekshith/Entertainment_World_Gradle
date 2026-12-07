package com.talentplatform.brand.repository;

import com.talentplatform.brand.model.BrandProfessionalContract;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BrandProfessionalContractRepository extends JpaRepository<BrandProfessionalContract, Long> {

    List<BrandProfessionalContract> findByBrandIdOrderByUpdatedAtDesc(Long brandId);

    Optional<BrandProfessionalContract> findByIdAndBrandId(Long id, Long brandId);

    List<BrandProfessionalContract> findByProfessionalEmailIgnoreCaseOrderByUpdatedAtDesc(String professionalEmail);

    List<BrandProfessionalContract> findByProfessionalUserIdOrderByUpdatedAtDesc(Long professionalUserId);

    List<BrandProfessionalContract> findByStatus(String status);
}
