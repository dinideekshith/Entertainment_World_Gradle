package com.talentplatform.brand.repository;

import com.talentplatform.brand.model.SquadGroupMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SquadGroupMessageRepository extends JpaRepository<SquadGroupMessage, Long> {
    List<SquadGroupMessage> findBySquadIdOrderBySentAtAscIdAsc(Long squadId);
}
