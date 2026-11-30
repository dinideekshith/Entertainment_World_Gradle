package com.example.demo.repository;

import com.example.demo.model.PlatformPaymentRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PlatformPaymentRecordRepository extends JpaRepository<PlatformPaymentRecord, Long> {

    @Query("SELECT p FROM PlatformPaymentRecord p WHERE p.payer.id = :userId OR p.receiver.id = :userId ORDER BY p.id DESC")
    List<PlatformPaymentRecord> findByParticipantId(@Param("userId") Long userId);

    List<PlatformPaymentRecord> findByRelatedModuleAndRelatedRecordIdOrderByIdDesc(String relatedModule, Long relatedRecordId);
}
