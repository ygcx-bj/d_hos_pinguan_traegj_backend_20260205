package com.trae.pinguan.web;

import com.trae.pinguan.domain.entity.ConstInitInstitution;
import com.trae.pinguan.domain.entity.Institution;
import com.trae.pinguan.service.ConstInitInstitutionService;
import com.trae.pinguan.service.InstitutionService;
import com.trae.pinguan.web.dto.ApiResponse;
import com.trae.pinguan.web.dto.InstitutionImportRequest;
import com.trae.pinguan.web.dto.InstitutionImportPrecheckResponse;
import com.trae.pinguan.web.dto.InstitutionSaveRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/institutions")
@RequiredArgsConstructor
@Tag(name = "后台机构")
@SecurityRequirement(name = "BearerAuth")
public class AdminInstitutionController {
    private final InstitutionService institutionService;
    private final ConstInitInstitutionService directoryService;
    private final HttpServletRequest request;

    private void requireCommitteeOrOps() {
        Object roleObj = request.getAttribute("role");
        String role = roleObj == null ? null : roleObj.toString();
        if (!"OPS".equals(role) && !"COMMITTEE_ADMIN".equals(role) && !"COMMITTEE".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限");
        }
    }

    // 以下 4 个接口维护机构目录 const_init_institutions，{id} 为目录 ID，与 institutions 的 ID 不对应

    @GetMapping
    @Operation(summary = "机构目录列表（含完整统一社会信用代码，page 从 0 开始）")
    public ApiResponse<Page<ConstInitInstitution>> listDirectory(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        requireCommitteeOrOps();
        return ApiResponse.ok(directoryService.search(keyword, null, null, page, size, null, null));
    }

    @PostMapping
    @Operation(summary = "新增机构目录")
    public ApiResponse<ConstInitInstitution> createDirectory(@Valid @RequestBody InstitutionSaveRequest body) {
        requireCommitteeOrOps();
        return ApiResponse.ok(directoryService.create(body));
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新机构目录（同步已启用的机构记录）")
    public ApiResponse<ConstInitInstitution> updateDirectory(@PathVariable Long id,
                                                             @Valid @RequestBody InstitutionSaveRequest body) {
        requireCommitteeOrOps();
        return ApiResponse.ok(directoryService.update(id, body));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除机构目录（已有用户使用的不能删除）")
    public ApiResponse<Void> deleteDirectory(@PathVariable Long id) {
        requireCommitteeOrOps();
        directoryService.delete(id);
        return ApiResponse.ok(null);
    }

    // 以下接口针对已启用的机构 institutions

    @GetMapping("/export")
    @Operation(summary = "导出机构列表")
    public ApiResponse<List<Institution>> export(@RequestParam(required = false, defaultValue = "false") Boolean unknownRegionOnly) {
        requireCommitteeOrOps();
        List<Institution> all = institutionService.listAll();
        if (unknownRegionOnly != null && unknownRegionOnly) {
            List<Institution> filtered = new ArrayList<>();
            for (Institution inst : all) {
                if (inst.getRegion() == null || inst.getRegion().trim().isEmpty()) {
                    filtered.add(inst);
                }
            }
            return ApiResponse.ok(filtered);
        }
        return ApiResponse.ok(all);
    }

    @PostMapping("/import/precheck")
    @Operation(summary = "机构导入预检（不落库）")
    public ApiResponse<InstitutionImportPrecheckResponse> importPrecheck(@Valid @RequestBody InstitutionImportRequest requestBody) {
        requireCommitteeOrOps();
        List<Institution> existing = institutionService.listAll();
        Set<String> existingNames = new HashSet<>();
        Set<String> existingUscc = new HashSet<>();
        for (Institution inst : existing) {
            existingNames.add(inst.getName());
            existingUscc.add(inst.getUscc());
        }
        List<InstitutionImportPrecheckResponse.DuplicateItem> duplicates = new ArrayList<>();
        List<InstitutionImportRequest.InstitutionItem> candidates = requestBody.getItems();
        int willCreate = 0;
        for (InstitutionImportRequest.InstitutionItem item : candidates) {
            boolean nameDup = item.getName() != null && existingNames.contains(item.getName());
            boolean usccDup = item.getUscc() != null && existingUscc.contains(item.getUscc());
            if (nameDup || usccDup) {
                duplicates.add(new InstitutionImportPrecheckResponse.DuplicateItem(item.getName(), item.getUscc(), nameDup, usccDup));
            } else {
                willCreate += 1;
            }
        }
        InstitutionImportPrecheckResponse resp = new InstitutionImportPrecheckResponse(duplicates, willCreate, candidates.size());
        return ApiResponse.ok(resp);
    }

    @PostMapping("/import/confirm")
    @Operation(summary = "机构导入确认（落库，仅导入非重复项）")
    public ApiResponse<List<Institution>> importConfirm(@Valid @RequestBody InstitutionImportRequest requestBody) {
        requireCommitteeOrOps();
        List<Institution> existing = institutionService.listAll();
        Set<String> existingNames = new HashSet<>();
        Set<String> existingUscc = new HashSet<>();
        for (Institution inst : existing) {
            existingNames.add(inst.getName());
            existingUscc.add(inst.getUscc());
        }
        InstitutionImportRequest filtered = new InstitutionImportRequest();
        List<InstitutionImportRequest.InstitutionItem> items = new ArrayList<>();
        for (InstitutionImportRequest.InstitutionItem item : requestBody.getItems()) {
            boolean nameDup = item.getName() != null && existingNames.contains(item.getName());
            boolean usccDup = item.getUscc() != null && existingUscc.contains(item.getUscc());
            if (!nameDup && !usccDup) {
                items.add(item);
            }
        }
        filtered.setItems(items);
        return ApiResponse.ok(institutionService.importInstitutions(filtered));
    }

    @PutMapping("/{id}/region")
    @Operation(summary = "更新机构地区（{id} 为 institutions 的 ID）")
    public ApiResponse<Institution> updateRegion(@PathVariable Long id, @RequestParam String region) {
        requireCommitteeOrOps();
        com.trae.pinguan.web.dto.InstitutionUpdateRequest req = new com.trae.pinguan.web.dto.InstitutionUpdateRequest();
        req.setRegion(region);
        return ApiResponse.ok(institutionService.update(id, req));
    }
}
