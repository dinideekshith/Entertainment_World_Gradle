package in.sp.main.repository;

import in.sp.main.entity.ProductionScheduleItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ProductionScheduleItemRepository extends JpaRepository<ProductionScheduleItem, Long> {
    List<ProductionScheduleItem> findByCompanyIdOrderByScheduleDateAscIdDesc(Long companyId);
    List<ProductionScheduleItem> findByProjectIdOrderByScheduleDateAscIdDesc(Long projectId);
    Optional<ProductionScheduleItem> findByIdAndCompanyId(Long id, Long companyId);
}
