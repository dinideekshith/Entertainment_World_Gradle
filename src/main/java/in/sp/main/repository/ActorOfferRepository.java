package in.sp.main.repository;

import in.sp.main.entity.ActorOffer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ActorOfferRepository extends JpaRepository<ActorOffer, Long> {
    List<ActorOffer> findByCompanyIdOrderByIdDesc(Long companyId);
    List<ActorOffer> findByArtistIdOrderByIdDesc(Long artistId);
    Optional<ActorOffer> findFirstByApplicationIdOrderByIdDesc(Long applicationId);

    default Optional<ActorOffer> findByApplicationId(Long applicationId) {
        return findFirstByApplicationIdOrderByIdDesc(applicationId);
    }
    Optional<ActorOffer> findByIdAndCompanyId(Long id, Long companyId);
    Optional<ActorOffer> findByIdAndArtistId(Long id, Long artistId);
}
