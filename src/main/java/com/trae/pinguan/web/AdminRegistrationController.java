package com.trae.pinguan.web;

import com.trae.pinguan.domain.entity.Registration;
import com.trae.pinguan.domain.enums.RoleType;
import com.trae.pinguan.service.RegistrationExportService;
import com.trae.pinguan.service.RegistrationService;
import com.trae.pinguan.web.dto.ApiResponse;
import com.trae.pinguan.web.dto.AutoGroupRequest;
import com.trae.pinguan.web.dto.BatchClassificationRequest;
import com.trae.pinguan.web.dto.GroupedRegistrationResponse;
import com.trae.pinguan.web.dto.RegistrationFilterItem;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.trae.pinguan.web.dto.PageResult;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/registrations")
@RequiredArgsConstructor
@Tag(name = "后台报名")
@SecurityRequirement(name = "BearerAuth")
public class AdminRegistrationController {
    private final RegistrationService registrationService;
    private final RegistrationExportService registrationExportService;

    @PostMapping("/batch-classify")
    @Operation(summary = "后台批量分类")
    public ApiResponse<List<Registration>> batchClassify(@Valid @RequestBody BatchClassificationRequest request) {
        return ApiResponse.ok(registrationService.batchClassify(request));
    }

    @PostMapping("/auto-group")
    @Operation(summary = "后台自动分组")
    public ApiResponse<List<Registration>> autoGroup(@Valid @RequestBody AutoGroupRequest request) {
        return ApiResponse.ok(registrationService.autoGroup(request));
    }

    @GetMapping("/filter")
    @Operation(summary = "后台报名筛选（分页，page从1开始）")
    public ApiResponse<PageResult<RegistrationFilterItem>> filter(@RequestParam Long competitionId,
                                                                  @RequestParam(required = false) com.trae.pinguan.domain.enums.RegistrationStatus status,
                                                                  @RequestParam(required = false) com.trae.pinguan.domain.enums.GroupType groupType,
                                                                  @RequestParam(required = false) String groupCode,
                                                                  @RequestParam(required = false) String projectName,
                                                                  @RequestParam(required = false) String institutionName,
                                                                  @RequestParam(required = false) String methodCode,
                                                                  @RequestParam(required = false) String subjectTypeCode,
                                                                  @RequestParam(required = false) Boolean hasPaymentProof,
                                                                  @Parameter(description = "true 时只返回有效报名，排除草稿和已退回项目（分组、分配专家时使用）")
                                                                  @RequestParam(defaultValue = "false") boolean effectiveOnly,
                                                                  @RequestParam(defaultValue = "1") int page,
                                                                  @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(PageResult.of(registrationService.filterRegistrations(
                competitionId,
                status,
                groupType,
                groupCode,
                projectName,
                institutionName,
                methodCode,
                subjectTypeCode,
                hasPaymentProof,
                effectiveOnly,
                page,
                size
        )));
    }

    @GetMapping("/interview-groups")
    @Operation(summary = "后台面谈分组（仅进阶组）")
    public ApiResponse<List<GroupedRegistrationResponse>> interviewGroups(@RequestParam Long competitionId) {
        return ApiResponse.ok(registrationService.groupByGroupCode(competitionId, com.trae.pinguan.domain.enums.GroupType.ADVANCED));
    }

    @GetMapping("/final-groups")
    @Operation(summary = "后台决赛分组")
    public ApiResponse<List<GroupedRegistrationResponse>> finalGroups(@RequestParam Long competitionId) {
        return ApiResponse.ok(registrationService.groupByGroupCode(competitionId));
    }
    
    @PostMapping("/fix-invalid-codes")
    @Operation(summary = "修复无效的字典code（临时维护接口）")
    public ApiResponse<String> fixInvalidCodes() {
        String result = registrationService.fixInvalidDictionaryCodes();
        return ApiResponse.ok(result);
    }

    @GetMapping("/export/summaries")
    @Operation(summary = "批量导出项目摘要 Excel",
            description = "默认导出当前赛事全部正式报名；传 ids 则仅导出指定项目编号")
    public void exportSummaries(@RequestParam Long competitionId,
                                @RequestParam(required = false) String ids,
                                HttpServletRequest request,
                                HttpServletResponse response) throws java.io.IOException {
        requireCommitteeOrOps(request);
        registrationExportService.exportProjectSummaries(
                competitionId, parseRegistrationIds(ids), response);
    }

    @GetMapping("/export/activity-details")
    @Operation(summary = "批量导出报名活动信息 Excel",
            description = "默认导出当前赛事全部正式报名；传 ids 则仅导出指定项目编号")
    public void exportActivityDetails(@RequestParam Long competitionId,
                                      @RequestParam(required = false) String ids,
                                      HttpServletRequest request,
                                      HttpServletResponse response) throws java.io.IOException {
        requireCommitteeOrOps(request);
        registrationExportService.exportActivityDetails(
                competitionId, parseRegistrationIds(ids), response);
    }

    private void requireCommitteeOrOps(HttpServletRequest request) {
        String role = (String) request.getAttribute("role");
        if (!RoleType.OPS.name().equals(role) && !RoleType.COMMITTEE_ADMIN.name().equals(role)) {
            throw new IllegalArgumentException("无权限");
        }
    }

    private List<Long> parseRegistrationIds(String ids) {
        if (ids == null || ids.trim().isEmpty()) {
            return null;
        }
        return Arrays.stream(ids.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(Long::valueOf)
                .collect(Collectors.toList());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除报名（OPS或委员会管理员）", description = "级联删除报名及所有关联数据")
    public ApiResponse<String> deleteRegistration(
            @Parameter(description = "报名ID", required = true) @PathVariable Long id,
            HttpServletRequest request) {
        try {
            requireCommitteeOrOps(request);
            registrationService.deleteRegistration(id);
            return ApiResponse.ok("报名已删除");
        } catch (IllegalArgumentException e) {
            return ApiResponse.fail(e.getMessage());
        }
    }
}
