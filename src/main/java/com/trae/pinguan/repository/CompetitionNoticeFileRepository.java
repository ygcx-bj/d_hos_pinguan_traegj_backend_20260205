package com.trae.pinguan.repository;

import com.trae.pinguan.domain.entity.CompetitionNoticeFile;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CompetitionNoticeFileRepository extends JpaRepository<CompetitionNoticeFile, Long> {

    List<CompetitionNoticeFile> findByCompetitionIdOrderBySortOrderAscIdAsc(Long competitionId);
}
