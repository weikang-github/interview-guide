package interview.guide.modules.resume.repository;

import interview.guide.modules.resume.model.ResumeOptimizationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 简历优化记录Repository
 * Resume Optimization Record Repository
 */
@Repository
public interface ResumeOptimizationRepository extends JpaRepository<ResumeOptimizationEntity, Long> {

    List<ResumeOptimizationEntity> findByResumeIdOrderByCreatedAtDesc(Long resumeId);
}
