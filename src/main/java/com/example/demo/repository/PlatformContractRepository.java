package com.example.demo.repository;

import com.example.demo.model.PlatformContract;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PlatformContractRepository extends JpaRepository<PlatformContract, Long> {

    @Query("SELECT c FROM PlatformContract c WHERE c.firstParty.id = :userId OR c.secondParty.id = :userId ORDER BY c.id DESC")
    List<PlatformContract> findByPartyId(@Param("userId") Long userId);

    List<PlatformContract> findByRelatedModuleAndRelatedRecordIdOrderByIdDesc(String relatedModule, Long relatedRecordId);
}
