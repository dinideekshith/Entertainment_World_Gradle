package com.talentplatform.brand.repository;

import com.talentplatform.brand.model.ContractDeliverable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ContractDeliverableRepository extends JpaRepository<ContractDeliverable, Long> {

    List<ContractDeliverable> findByContractIdOrderByIdAsc(Long contractId);

    Optional<ContractDeliverable> findByIdAndContractId(Long id, Long contractId);
}
