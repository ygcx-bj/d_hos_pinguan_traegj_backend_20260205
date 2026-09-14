package com.trae.pinguan.repository;

import com.trae.pinguan.domain.entity.ProjectSummary;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProjectSummaryRepository extends JpaRepository<ProjectSummary, Long> {
    Optional<ProjectSummary> findByRegistrationId(Long registrationId);

    @Query("SELECT s FROM ProjectSummary s JOIN FETCH s.registration r WHERE r.id IN :ids")
    List<ProjectSummary> findByRegistrationIdIn(@Param("ids") Collection<Long> ids);
}
