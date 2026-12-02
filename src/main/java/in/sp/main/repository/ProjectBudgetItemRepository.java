package in.sp.main.repository;

import in.sp.main.entity.ProjectBudgetItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ProjectBudgetItemRepository extends JpaRepository<ProjectBudgetItem, Long> {
    List<ProjectBudgetItem> findByCompanyIdOrderByIdDesc(Long companyId);
    List<ProjectBudgetItem> findByProjectIdOrderByIdDesc(Long projectId);
    Optional<ProjectBudgetItem> findByIdAndCompanyId(Long id, Long companyId);
}
