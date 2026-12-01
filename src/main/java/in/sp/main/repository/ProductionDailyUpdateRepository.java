package in.sp.main.repository;

import in.sp.main.entity.ProductionDailyUpdate;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductionDailyUpdateRepository extends JpaRepository<ProductionDailyUpdate, Long> {
    List<ProductionDailyUpdate> findByCompanyIdOrderByUpdateDateDescIdDesc(Long companyId);
    List<ProductionDailyUpdate> findByProjectIdOrderByUpdateDateDescIdDesc(Long projectId);
}
