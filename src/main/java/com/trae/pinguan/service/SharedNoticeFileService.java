package com.trae.pinguan.service;

import com.trae.pinguan.domain.entity.SharedNoticeFile;
import com.trae.pinguan.repository.SharedNoticeFileRepository;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class SharedNoticeFileService {

    private final SharedNoticeFileRepository sharedNoticeFileRepository;
    private final FileStorageService fileStorageService;

    public List<SharedNoticeFile> list() {
        return sharedNoticeFileRepository.findAllByOrderBySortOrderAscIdAsc();
    }

    public SharedNoticeFile get(Long fileId) {
        return sharedNoticeFileRepository.findById(fileId)
                .orElseThrow(() -> new IllegalArgumentException("文件不存在"));
    }

    @Transactional
    public SharedNoticeFile upload(String title, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请选择要上传的文件");
        }

        String originalName = file.getOriginalFilename();
        if (!StringUtils.hasText(originalName)) {
            originalName = "通知文件";
        }

        String objectName = fileStorageService.store("shared-notice-files", file);
        int nextSort = sharedNoticeFileRepository.findAllByOrderBySortOrderAscIdAsc().size();

        SharedNoticeFile noticeFile = SharedNoticeFile.builder()
                .title(StringUtils.hasText(title) ? title.trim() : originalName)
                .fileName(originalName)
                .fileUrl(objectName)
                .sortOrder(nextSort)
                .uploadedAt(LocalDateTime.now())
                .build();
        return sharedNoticeFileRepository.save(noticeFile);
    }

    @Transactional
    public SharedNoticeFile updateTitle(Long fileId, String title) {
        SharedNoticeFile noticeFile = get(fileId);
        if (!StringUtils.hasText(title)) {
            throw new IllegalArgumentException("展示名称不能为空");
        }
        noticeFile.setTitle(title.trim());
        return sharedNoticeFileRepository.save(noticeFile);
    }

    @Transactional
    public void delete(Long fileId) {
        SharedNoticeFile noticeFile = get(fileId);
        fileStorageService.delete(noticeFile.getFileUrl());
        sharedNoticeFileRepository.delete(noticeFile);
    }
}
