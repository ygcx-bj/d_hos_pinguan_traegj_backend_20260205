package com.trae.pinguan.repository;

import com.trae.pinguan.domain.entity.SharedNoticeFile;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SharedNoticeFileRepository extends JpaRepository<SharedNoticeFile, Long> {

    List<SharedNoticeFile> findAllByOrderBySortOrderAscIdAsc();
}
