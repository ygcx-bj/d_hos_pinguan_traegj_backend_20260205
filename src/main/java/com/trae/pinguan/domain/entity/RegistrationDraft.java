package com.trae.pinguan.domain.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.trae.pinguan.domain.enums.GroupType;
import java.time.LocalDateTime;
import javax.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "registration_drafts")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class RegistrationDraft {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "competition_id", nullable = false)
    @JsonIgnore
    private Competition competition;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "institution_id", nullable = false)
    @JsonIgnore
    private Institution institution;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "applicant_id", nullable = false)
    @JsonIgnore
    private UserAccount applicant;

    @Column(name = "project_name", nullable = false, length = 120)
    private String projectName;

    @Enumerated(EnumType.STRING)
    @Column(name = "group_type", nullable = false, length = 32)
    private GroupType groupType;

    /** 第一步基本信息：项目负责人姓名（非成员表圈长 LEADER） */
    @Column(name = "project_leader_name", length = 60)
    private String projectLeaderName;

    /** 第一步基本信息：项目负责人电话 */
    @Column(name = "project_leader_phone", length = 20)
    private String projectLeaderPhone;

    /** 第一步基本信息：项目负责人职称 */
    @Column(name = "project_leader_title", length = 60)
    private String projectLeaderTitle;

    /** 用户自选的机构等级（字典 registration_institution_level 的 code） */
    @Column(name = "institution_level_code", length = 64)
    private String institutionLevelCode;

    /** 医院类型（字典 hospital_type 的 code） */
    @Column(name = "hospital_type_code", length = 64)
    private String hospitalTypeCode;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
