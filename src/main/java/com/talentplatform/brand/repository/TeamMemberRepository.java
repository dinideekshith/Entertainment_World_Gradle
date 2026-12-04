package com.talentplatform.brand.repository;

import com.talentplatform.brand.model.TeamMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TeamMemberRepository extends JpaRepository<TeamMember, Long> {
    List<TeamMember> findByBrandId(Long brandId);
    List<TeamMember> findByBrandIdOrderByCreatedAtAscIdAsc(Long brandId);
    long countByBrandId(Long brandId);
    long countByBrandIdAndStatusNot(Long brandId, String status);
    Optional<TeamMember> findByInviteToken(String inviteToken);
    Optional<TeamMember> findFirstByBrandIdAndEmailIgnoreCase(Long brandId, String email);
    Optional<TeamMember> findFirstByBrandIdAndUserIdAndStatus(Long brandId, Long userId, String status);
    Optional<TeamMember> findFirstByUserIdAndStatus(Long userId, String status);
    Optional<TeamMember> findFirstByEmailIgnoreCaseAndStatus(String email, String status);
}
