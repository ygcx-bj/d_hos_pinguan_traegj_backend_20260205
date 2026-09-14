package com.trae.pinguan.service;

import com.trae.pinguan.domain.entity.ActivityInfo;
import com.trae.pinguan.domain.entity.Competition;
import com.trae.pinguan.domain.entity.DictionaryItem;
import com.trae.pinguan.domain.entity.Institution;
import com.trae.pinguan.domain.entity.ProjectSummary;
import com.trae.pinguan.domain.entity.Registration;
import com.trae.pinguan.domain.enums.GroupType;
import com.trae.pinguan.domain.enums.RegistrationStatus;
import com.trae.pinguan.repository.ActivityInfoRepository;
import com.trae.pinguan.repository.CompetitionRepository;
import com.trae.pinguan.repository.DictionaryItemRepository;
import com.trae.pinguan.repository.ProjectSummaryRepository;
import com.trae.pinguan.repository.RegistrationRepository;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RegistrationExportService {
    private static final String REGISTRATION_INSTITUTION_LEVEL_TYPE = "registration_institution_level";
    private static final String HOSPITAL_TYPE = "hospital_type";

    private final RegistrationRepository registrationRepository;
    private final ProjectSummaryRepository projectSummaryRepository;
    private final ActivityInfoRepository activityInfoRepository;
    private final DictionaryItemRepository dictionaryItemRepository;
    private final CompetitionRepository competitionRepository;

    @Transactional(readOnly = true)
    public void exportProjectSummaries(Long competitionId, List<Long> registrationIds,
                                       HttpServletResponse response) throws IOException {
        ExportContext ctx = buildContext(competitionId, registrationIds);
        String[] headers = {
                "项目编号", "项目名称", "医疗机构", "机构等级", "医院类型", "竞赛组别",
                "主题", "计划", "问题结构与对策措施探讨", "对策行动过程",
                "成果表现", "讨论总结", "运作", "展示"
        };
        writeWorkbook(response, "项目摘要_" + ctx.dateSuffix + ".xlsx", "项目摘要", headers, ctx, (row, reg, col) -> {
            ProjectSummary summary = ctx.summaryMap.get(reg.getId());
            row.createCell(col++).setCellValue(s(reg.getId()));
            row.createCell(col++).setCellValue(s(reg.getProjectName()));
            row.createCell(col++).setCellValue(s(institutionName(reg)));
            row.createCell(col++).setCellValue(s(ctx.institutionLevelLabel(reg)));
            row.createCell(col++).setCellValue(s(ctx.hospitalTypeLabel(reg)));
            row.createCell(col++).setCellValue(s(groupTypeLabel(reg.getGroupType())));
            row.createCell(col++).setCellValue(summary != null ? s(summary.getTheme()) : "");
            row.createCell(col++).setCellValue(summary != null ? s(summary.getPlan()) : "");
            row.createCell(col++).setCellValue(summary != null ? s(summary.getProblem()) : "");
            row.createCell(col++).setCellValue(summary != null ? s(summary.getAction()) : "");
            row.createCell(col++).setCellValue(summary != null ? s(summary.getSuccess()) : "");
            row.createCell(col++).setCellValue(summary != null ? s(summary.getDiscussion()) : "");
            row.createCell(col++).setCellValue(summary != null ? s(summary.getOperation()) : "");
            row.createCell(col).setCellValue(summary != null ? s(summary.getPresentation()) : "");
        });
    }

    @Transactional(readOnly = true)
    public void exportActivityDetails(Long competitionId, List<Long> registrationIds,
                                      HttpServletResponse response) throws IOException {
        ExportContext ctx = buildContext(competitionId, registrationIds);
        String[] headers = {
                "项目编号", "项目名称", "医疗机构", "机构等级", "医院类型", "竞赛组别",
                "项目负责人", "联系方式", "项目负责人职称",
                "活动主题", "关键词", "主题类型", "运用手法", "改善就医感受", "医疗质量安全主题",
                "平均工作年限", "平均年龄", "是否跨部门", "是否与数字化/AI相关"
        };
        writeWorkbook(response, "报名活动信息_" + ctx.dateSuffix + ".xlsx", "活动信息", headers, ctx, (row, reg, col) -> {
            ActivityInfo activity = ctx.activityMap.get(reg.getId());
            row.createCell(col++).setCellValue(s(reg.getId()));
            row.createCell(col++).setCellValue(s(reg.getProjectName()));
            row.createCell(col++).setCellValue(s(institutionName(reg)));
            row.createCell(col++).setCellValue(s(ctx.institutionLevelLabel(reg)));
            row.createCell(col++).setCellValue(s(ctx.hospitalTypeLabel(reg)));
            row.createCell(col++).setCellValue(s(groupTypeLabel(reg.getGroupType())));
            row.createCell(col++).setCellValue(s(reg.getProjectLeaderName()));
            row.createCell(col++).setCellValue(s(reg.getProjectLeaderPhone()));
            row.createCell(col++).setCellValue(s(reg.getProjectLeaderTitle()));
            if (activity == null) {
                for (int i = col; i < headers.length; i++) {
                    row.createCell(i).setCellValue("");
                }
                return;
            }
            row.createCell(col++).setCellValue(s(activity.getTheme()));
            row.createCell(col++).setCellValue(s(activity.getKeywords()));
            row.createCell(col++).setCellValue(s(ctx.dictLabel(activity.getSubjectTypeCode())));
            row.createCell(col++).setCellValue(s(ctx.methodLabel(activity)));
            row.createCell(col++).setCellValue(s(ctx.experienceImproveLabel(activity)));
            row.createCell(col++).setCellValue(s(ctx.qualityTopicLabel(activity)));
            row.createCell(col++).setCellValue(
                    activity.getAvgWorkYears() != null ? activity.getAvgWorkYears() + " 年" : "");
            row.createCell(col++).setCellValue(
                    activity.getAvgAge() != null ? activity.getAvgAge() + " 岁" : "");
            row.createCell(col++).setCellValue(Boolean.TRUE.equals(activity.getCrossDepartment()) ? "是" : "否");
            row.createCell(col).setCellValue(
                    Boolean.TRUE.equals(activity.getRelatedToDigitalAi()) ? "是" : "否");
        });
    }

    private ExportContext buildContext(Long competitionId, List<Long> registrationIds) {
        if (competitionId == null) {
            throw new IllegalArgumentException("请选择赛事");
        }
        Competition competition = competitionRepository.findById(competitionId)
                .orElseThrow(() -> new IllegalArgumentException("赛事不存在"));
        List<Long> ids = resolveRegistrationIds(competitionId, registrationIds);
        if (ids.isEmpty()) {
            throw new IllegalArgumentException("没有可导出的报名记录");
        }
        List<Registration> registrations = registrationRepository.findByIdInWithInstitution(ids).stream()
                .sorted(Comparator.comparing(Registration::getId))
                .collect(Collectors.toList());
        Map<Long, ProjectSummary> summaryMap = projectSummaryRepository.findByRegistrationIdIn(ids).stream()
                .collect(Collectors.toMap(s -> s.getRegistration().getId(), s -> s, (a, b) -> a));
        Map<Long, ActivityInfo> activityMap = activityInfoRepository.findByRegistrationIdIn(ids).stream()
                .collect(Collectors.toMap(ActivityInfo::getRegistrationId, a -> a, (a, b) -> a));

        java.util.Set<String> codes = new java.util.HashSet<>();
        for (Registration reg : registrations) {
            if (reg.getInstitutionLevelCode() != null) {
                codes.add(reg.getInstitutionLevelCode());
            }
            if (reg.getHospitalTypeCode() != null) {
                codes.add(reg.getHospitalTypeCode());
            }
        }
        for (ActivityInfo activity : activityMap.values()) {
            addCode(codes, activity.getSubjectTypeCode());
            addCode(codes, activity.getMethodCode());
            addCode(codes, activity.getExperienceImproveCode());
            addCode(codes, activity.getQualityTopicCode());
        }
        Map<String, String> labelByCode = new HashMap<>();
        Map<String, String> labelByTypeCode = new HashMap<>();
        if (!codes.isEmpty()) {
            dictionaryItemRepository.findByCodes(codes).forEach(item -> {
                labelByCode.putIfAbsent(item.getCode(), item.getLabel());
                labelByTypeCode.putIfAbsent(item.getType() + ":" + item.getCode(), item.getLabel());
            });
        }

        ExportContext ctx = new ExportContext();
        ctx.competitionName = competition.getName();
        ctx.dateSuffix = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        ctx.registrations = registrations;
        ctx.summaryMap = summaryMap;
        ctx.activityMap = activityMap;
        ctx.labelByCode = labelByCode;
        ctx.labelByTypeCode = labelByTypeCode;
        return ctx;
    }

    private List<Long> resolveRegistrationIds(Long competitionId, List<Long> registrationIds) {
        if (registrationIds != null && !registrationIds.isEmpty()) {
            return registrationIds.stream().distinct().sorted().collect(Collectors.toList());
        }
        return registrationRepository.findByCompetitionId(competitionId).stream()
                .filter(r -> r.getStatus() != RegistrationStatus.DRAFT)
                .map(Registration::getId)
                .sorted()
                .collect(Collectors.toList());
    }

    private void writeWorkbook(HttpServletResponse response, String filename, String sheetName,
                               String[] headers, ExportContext ctx, RowWriter writer) throws IOException {
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8.name());
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encoded);

        try (Workbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet(sheetName);
            CellStyle headerStyle = wb.createCellStyle();
            headerStyle.setFillForegroundColor(IndexedColors.CORNFLOWER_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Font headerFont = wb.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, Math.min(256 * 24, 256 * 40));
            }

            int rowIdx = 1;
            for (Registration reg : ctx.registrations) {
                Row row = sheet.createRow(rowIdx++);
                writer.write(row, reg, 0);
            }
            wb.write(response.getOutputStream());
        }
    }

    private static void addCode(java.util.Set<String> codes, String code) {
        if (code != null && !code.trim().isEmpty()) {
            codes.add(code.trim());
        }
    }

    private static String institutionName(Registration reg) {
        Institution institution = reg.getInstitution();
        return institution != null ? institution.getName() : "";
    }

    private static String groupTypeLabel(GroupType groupType) {
        if (groupType == null) {
            return "";
        }
        switch (groupType) {
            case BASIC:
                return "基层组";
            case COMPREHENSIVE:
                return "综合组";
            case ADVANCED:
                return "进阶组";
            default:
                return groupType.name();
        }
    }

    private static String s(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    @FunctionalInterface
    private interface RowWriter {
        void write(Row row, Registration reg, int startCol);
    }

    private static final class ExportContext {
        private String competitionName;
        private String dateSuffix;
        private List<Registration> registrations = new ArrayList<>();
        private Map<Long, ProjectSummary> summaryMap = new HashMap<>();
        private Map<Long, ActivityInfo> activityMap = new HashMap<>();
        private Map<String, String> labelByCode = new HashMap<>();
        private Map<String, String> labelByTypeCode = new HashMap<>();

        private String institutionLevelLabel(Registration reg) {
            String code = reg.getInstitutionLevelCode();
            if (code == null || code.trim().isEmpty()) {
                Institution institution = reg.getInstitution();
                return institution != null && institution.getLevel() != null ? institution.getLevel() : "";
            }
            String label = labelByTypeCode.get(REGISTRATION_INSTITUTION_LEVEL_TYPE + ":" + code);
            return label != null ? label : code;
        }

        private String hospitalTypeLabel(Registration reg) {
            String code = reg.getHospitalTypeCode();
            if (code == null || code.trim().isEmpty()) {
                return "";
            }
            String label = labelByTypeCode.get(HOSPITAL_TYPE + ":" + code);
            return label != null ? label : code;
        }

        private String dictLabel(String code) {
            if (code == null || code.trim().isEmpty()) {
                return "";
            }
            return labelByCode.getOrDefault(code, code);
        }

        private String methodLabel(ActivityInfo activity) {
            if ("other".equalsIgnoreCase(activity.getMethodCode())) {
                return activity.getMethodOther() != null ? activity.getMethodOther() : "其他";
            }
            return dictLabel(activity.getMethodCode());
        }

        private String experienceImproveLabel(ActivityInfo activity) {
            if ("other".equalsIgnoreCase(activity.getExperienceImproveCode())) {
                return activity.getExperienceImproveOther() != null ? activity.getExperienceImproveOther() : "其他";
            }
            return dictLabel(activity.getExperienceImproveCode());
        }

        private String qualityTopicLabel(ActivityInfo activity) {
            if ("other".equalsIgnoreCase(activity.getQualityTopicCode())) {
                return activity.getQualityTopicOther() != null ? activity.getQualityTopicOther() : "其他";
            }
            return dictLabel(activity.getQualityTopicCode());
        }
    }
}
