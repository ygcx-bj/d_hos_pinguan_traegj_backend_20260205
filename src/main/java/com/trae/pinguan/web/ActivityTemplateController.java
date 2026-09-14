package com.trae.pinguan.web;

import com.trae.pinguan.config.MinioProperties;
import com.trae.pinguan.domain.entity.ActivityTemplate;
import com.trae.pinguan.service.ActivityTemplateService;
import com.trae.pinguan.service.FileStorageService;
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
@RequestMapping("/api/activity-templates")
@RequiredArgsConstructor
@Tag(name = "活动模板")
@SecurityRequirement(name = "BearerAuth")
public class ActivityTemplateController {
    private final ActivityTemplateService activityTemplateService;
    private final FileStorageService fileStorageService;
    private final MinioProperties minioProperties;

    @PostMapping
    @Operation(summary = "上传活动模板")
    public ApiResponse<ActivityTemplate> upload(@RequestParam String type,
                                                @RequestPart MultipartFile file) {
        return ApiResponse.ok(activityTemplateService.upload(type, file));
    }

    @GetMapping
    @Operation(summary = "活动模板列表")
    public ApiResponse<List<ActivityTemplate>> list(@RequestParam(required = false) String type) {
        return ApiResponse.ok(activityTemplateService.list(type));
    }

    @GetMapping("/{id}/download")
    @Operation(summary = "下载活动模板")
    public ResponseEntity<InputStreamResource> download(@PathVariable Long id) {
        ActivityTemplate template = activityTemplateService.get(id);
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

    @DeleteMapping("/{id}")
    @Operation(summary = "删除活动模板")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        activityTemplateService.delete(id);
        return ApiResponse.ok(null);
    }
}
