package com.trae.pinguan.web;

import com.trae.pinguan.config.MinioProperties;
import com.trae.pinguan.domain.entity.CompetitionTemplate;
import com.trae.pinguan.service.FileStorageService;
import com.trae.pinguan.service.TemplateService;
import com.trae.pinguan.web.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/competitions")
@RequiredArgsConstructor
@Tag(name = "赛事模板")
@SecurityRequirement(name = "BearerAuth")
public class TemplateController {
    private final TemplateService templateService;
    private final FileStorageService fileStorageService;
    private final MinioProperties minioProperties;

    @PostMapping("/{id}/templates")
    @Operation(summary = "上传赛事模板")
    public ApiResponse<CompetitionTemplate> upload(@PathVariable Long id,
                                                   @RequestParam String type,
                                                   @RequestPart MultipartFile file) {
        return ApiResponse.ok(templateService.upload(id, type, file));
    }

    @GetMapping("/{id}/templates")
    @Operation(summary = "查询赛事模板列表")
    public ApiResponse<List<CompetitionTemplate>> list(@PathVariable Long id) {
        return ApiResponse.ok(templateService.list(id));
    }

    @GetMapping("/{id}/templates/{templateId}/download")
    @Operation(summary = "下载赛事模板")
    public ResponseEntity<InputStreamResource> download(@PathVariable Long id, @PathVariable Long templateId) {
        CompetitionTemplate template = templateService.get(id, templateId);
        String bucketName = minioProperties.getBucket().getRegistrationFiles();
        InputStream inputStream = fileStorageService.getInputStream(template.getFileUrl(), bucketName);

        String encodedFilename;
        try {
            encodedFilename = URLEncoder.encode(template.getFileName(), "UTF-8").replace("+", "%20");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException("UTF-8 encoding not supported", e);
        }

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encodedFilename)
                .body(new InputStreamResource(inputStream));
    }

    @DeleteMapping("/{id}/templates/{templateId}")
    @Operation(summary = "删除赛事模板")
    public ApiResponse<Void> delete(@PathVariable Long id, @PathVariable Long templateId) {
        templateService.delete(id, templateId);
        return ApiResponse.ok(null);
    }
}
