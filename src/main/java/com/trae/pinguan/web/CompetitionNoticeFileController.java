package com.trae.pinguan.web;

import com.trae.pinguan.config.MinioProperties;
import com.trae.pinguan.domain.entity.CompetitionNoticeFile;
import com.trae.pinguan.domain.enums.RoleType;
import com.trae.pinguan.service.CompetitionNoticeFileService;
import com.trae.pinguan.service.FileStorageService;
import com.trae.pinguan.web.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.List;
import java.util.Locale;
import javax.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/competitions/{competitionId}/notice-files")
@RequiredArgsConstructor
@Tag(name = "赛事通知文件")
@SecurityRequirement(name = "BearerAuth")
public class CompetitionNoticeFileController {

    private final CompetitionNoticeFileService noticeFileService;
    private final FileStorageService fileStorageService;
    private final MinioProperties minioProperties;
    private final HttpServletRequest httpRequest;

    @GetMapping
    @Operation(summary = "查询赛事通知文件列表")
    public ApiResponse<List<CompetitionNoticeFile>> list(@PathVariable Long competitionId) {
        return ApiResponse.ok(noticeFileService.list(competitionId));
    }

    @PostMapping
    @Operation(summary = "上传赛事通知文件", description = "仅限组委会管理员与系统运维")
    public ApiResponse<CompetitionNoticeFile> upload(@PathVariable Long competitionId,
                                                     @RequestParam(required = false) String title,
                                                     @RequestPart MultipartFile file) {
        requireAdmin();
        return ApiResponse.ok(noticeFileService.upload(competitionId, title, file));
    }

    @PutMapping("/{fileId}")
    @Operation(summary = "更新通知文件展示名称")
    public ApiResponse<CompetitionNoticeFile> updateTitle(@PathVariable Long competitionId,
                                                          @PathVariable Long fileId,
                                                          @RequestParam String title) {
        requireAdmin();
        return ApiResponse.ok(noticeFileService.updateTitle(competitionId, fileId, title));
    }

    @DeleteMapping("/{fileId}")
    @Operation(summary = "删除赛事通知文件")
    public ApiResponse<Void> delete(@PathVariable Long competitionId, @PathVariable Long fileId) {
        requireAdmin();
        noticeFileService.delete(competitionId, fileId);
        return ApiResponse.ok(null);
    }

    @GetMapping("/{fileId}/download")
    @Operation(summary = "下载/预览赛事通知文件")
    public ResponseEntity<InputStreamResource> download(@PathVariable Long competitionId,
                                                        @PathVariable Long fileId,
                                                        @RequestParam(defaultValue = "false") boolean inline) {
        CompetitionNoticeFile noticeFile = noticeFileService.get(competitionId, fileId);
        String bucketName = minioProperties.getBucket().getRegistrationFiles();
        InputStream inputStream = fileStorageService.getInputStream(noticeFile.getFileUrl(), bucketName);

        String encodedFilename;
        try {
            encodedFilename = URLEncoder.encode(noticeFile.getFileName(), "UTF-8").replace("+", "%20");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException("UTF-8 encoding not supported", e);
        }

        MediaType mediaType = resolveMediaType(noticeFile.getFileName());
        String disposition = inline ? "inline" : "attachment";

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        disposition + "; filename*=UTF-8''" + encodedFilename)
                .body(new InputStreamResource(inputStream));
    }

    private void requireAdmin() {
        String role = (String) httpRequest.getAttribute("role");
        if (!RoleType.COMMITTEE_ADMIN.name().equals(role) && !RoleType.OPS.name().equals(role)) {
            throw new IllegalArgumentException("无权管理赛事通知文件");
        }
    }

    private MediaType resolveMediaType(String fileName) {
        if (fileName == null) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
        String lower = fileName.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".pdf")) {
            return MediaType.APPLICATION_PDF;
        }
        if (lower.endsWith(".doc")) {
            return MediaType.parseMediaType("application/msword");
        }
        if (lower.endsWith(".docx")) {
            return MediaType.parseMediaType(
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        }
        return MediaType.APPLICATION_OCTET_STREAM;
    }
}
