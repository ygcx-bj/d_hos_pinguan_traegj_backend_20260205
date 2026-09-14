package com.trae.pinguan.service;

import com.trae.pinguan.domain.entity.CompetitionNoticeFile;
import com.trae.pinguan.repository.CompetitionNoticeFileRepository;
import com.trae.pinguan.repository.CompetitionRepository;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class CompetitionNoticeFileService {

    private final CompetitionNoticeFileRepository noticeFileRepository;
    private final CompetitionRepository competitionRepository;
    private final FileStorageService fileStorageService;

    public List<CompetitionNoticeFile> list(Long competitionId) {
        ensureCompetitionExists(competitionId);
        return noticeFileRepository.findByCompetitionIdOrderBySortOrderAscIdAsc(competitionId);
    }

    public CompetitionNoticeFile get(Long competitionId, Long fileId) {
        CompetitionNoticeFile file = noticeFileRepository.findById(fileId)
                .orElseThrow(() -> new IllegalArgumentException("通知文件不存在"));
        if (!file.getCompetitionId().equals(competitionId)) {
            throw new IllegalArgumentException("通知文件不属于该赛事");
        }
        return file;
    }

    @Transactional
    public CompetitionNoticeFile upload(Long competitionId, String title, MultipartFile file) {
        ensureCompetitionExists(competitionId);
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请选择要上传的文件");
        }

        String originalName = file.getOriginalFilename();
        if (!StringUtils.hasText(originalName)) {
            originalName = "通知文件";
        }

        String objectName = fileStorageService.store("competition-notices/" + competitionId, file);
        int nextSort = noticeFileRepository.findByCompetitionIdOrderBySortOrderAscIdAsc(competitionId).size();

        CompetitionNoticeFile noticeFile = CompetitionNoticeFile.builder()
                .competitionId(competitionId)
                .title(StringUtils.hasText(title) ? title.trim() : originalName)
                .fileName(originalName)
                .fileUrl(objectName)
                .sortOrder(nextSort)
                .uploadedAt(LocalDateTime.now())
                .build();
        return noticeFileRepository.save(noticeFile);
    }

    @Transactional
    public CompetitionNoticeFile updateTitle(Long competitionId, Long fileId, String title) {
        CompetitionNoticeFile noticeFile = get(competitionId, fileId);
        if (!StringUtils.hasText(title)) {
            throw new IllegalArgumentException("展示名称不能为空");
        }
        noticeFile.setTitle(title.trim());
        return noticeFileRepository.save(noticeFile);
    }

    @Transactional
    public void delete(Long competitionId, Long fileId) {
        CompetitionNoticeFile noticeFile = get(competitionId, fileId);
        fileStorageService.delete(noticeFile.getFileUrl());
        noticeFileRepository.delete(noticeFile);
    }

    private void ensureCompetitionExists(Long competitionId) {
        if (!competitionRepository.existsById(competitionId)) {
            throw new IllegalArgumentException("赛事不存在");
        }
    }
}
