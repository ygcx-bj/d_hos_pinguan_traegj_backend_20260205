package com.trae.pinguan.repository;

import com.trae.pinguan.domain.entity.Registration;
import com.trae.pinguan.domain.enums.GroupType;
import com.trae.pinguan.domain.enums.RegistrationStatus;
import com.trae.pinguan.web.dto.RegistrationFilterItem;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;

public interface RegistrationRepository extends JpaRepository<Registration, Long> {
    List<Registration> findByCompetitionId(Long competitionId);
    long countByCompetitionId(Long competitionId);

    /**
     * 某赛事在同届编号段（year*10000 .. year*10000+9999）内已使用的最大 4 位序号。
     * 无记录时返回 0，下一号即为 0001。
     */
    @Query("SELECT COALESCE(MAX(r.id - :yearBase), 0) FROM Registration r " +
            "WHERE r.competition.id = :competitionId " +
            "AND r.id >= :yearBase AND r.id < :yearBase + 10000")
    long findMaxSequenceForCompetitionAndYear(@Param("competitionId") Long competitionId,
                                              @Param("yearBase") long yearBase);

    /** 判断该赛事下是否已有任何已分组记录（group_code 非空） */
    @Query("SELECT COUNT(r) > 0 FROM Registration r WHERE r.competition.id = :competitionId AND r.groupCode IS NOT NULL AND r.groupCode <> ''")
    boolean existsGroupedByCompetitionId(@Param("competitionId") Long competitionId);
    List<Registration> findByCompetitionIdAndStatus(Long competitionId, RegistrationStatus status);
    List<Registration> findByApplicantId(Long applicantId);
    List<Registration> findByInstitutionId(Long institutionId);

    @Query("select r from Registration r join fetch r.institution where r.competition.id = :competitionId")
    List<Registration> findByCompetitionIdWithInstitution(@Param("competitionId") Long competitionId);

    @Query("select r from Registration r left join fetch r.institution where r.id in :ids")
    List<Registration> findByIdInWithInstitution(@Param("ids") java.util.Collection<Long> ids);

    @Query("select count(r) from Registration r where r.competition.id = :competitionId " +
            "and r.institution.id = :institutionId " +
            "and r.status in (com.trae.pinguan.domain.enums.RegistrationStatus.SUBMITTED, " +
            "com.trae.pinguan.domain.enums.RegistrationStatus.APPROVED)")
    long countActiveByCompetitionAndInstitution(@Param("competitionId") Long competitionId,
                                                @Param("institutionId") Long institutionId);

    // ── 现场竞赛 ──────────────────────────────────────────────────────────────

    @Query("select distinct r.finalSessionDate, r.finalSessionCode from Registration r " +
           "where r.competition.id = :competitionId and r.finalSessionCode is not null " +
           "order by r.finalSessionDate asc, r.finalSessionCode asc")
    List<Object[]> findDistinctFinalSessionsByCompetitionId(@Param("competitionId") Long competitionId);

    @Query("select distinct r.finalSessionCode from Registration r " +
           "where r.competition.id = :competitionId and r.finalSessionCode is not null " +
           "order by r.finalSessionCode")
    List<String> findDistinctFinalSessionCodesByCompetitionId(@Param("competitionId") Long competitionId);

    @Query("select r from Registration r join fetch r.institution " +
           "where r.competition.id = :competitionId and r.finalSessionCode = :sessionCode " +
           "order by r.finalSessionOrder asc nulls last")
    List<Registration> findByCompetitionIdAndFinalSessionCode(
            @Param("competitionId") Long competitionId,
            @Param("sessionCode") String sessionCode);

    @Query("select r from Registration r where r.competition.id = :competitionId " +
           "and r.finalSessionCode is not null")
    List<Registration> findAllWithFinalSessionByCompetitionId(@Param("competitionId") Long competitionId);

    @Query(value = "select new com.trae.pinguan.web.dto.RegistrationFilterItem(" +
            "r.id, r.projectName, i.name, r.institutionLevelCode, r.hospitalTypeCode, r.groupType, r.groupCode, r.status, r.submittedAt, " +
            "(select a.subjectTypeCode from ActivityInfo a where a.registration = r), " +
            "(select a.methodCode from ActivityInfo a where a.registration = r), " +
            "'', '', ap.name) " +
            "from Registration r " +
            "join r.institution i " +
            "left join r.applicant ap " +
            "where r.competition.id = :competitionId " +
            "and r.status <> com.trae.pinguan.domain.enums.RegistrationStatus.DRAFT " +
            "and (:status is null or r.status = :status) " +
            "and (:effectiveOnly = false or r.status in (" +
            "com.trae.pinguan.domain.enums.RegistrationStatus.SUBMITTED, " +
            "com.trae.pinguan.domain.enums.RegistrationStatus.APPROVED)) " +
            "and (:groupType is null or r.groupType = :groupType) " +
            "and (:groupCode is null or r.groupCode = :groupCode) " +
            "and (:projectName is null or r.projectName like concat('%', :projectName, '%')) " +
            "and (:institutionName is null or i.name like concat('%', :institutionName, '%')) " +
            "and (:methodCode is null or exists (select 1 from ActivityInfo a where a.registration = r and a.methodCode = :methodCode)) " +
            "and (:subjectTypeCode is null or exists (select 1 from ActivityInfo a where a.registration = r and a.subjectTypeCode = :subjectTypeCode)) " +
            "and (:hasPaymentProof is null or " +
            "(:hasPaymentProof = true and exists (select 1 from MaterialFile m where m.registration = r and m.type = 'payment_proof')) or " +
            "(:hasPaymentProof = false and not exists (select 1 from MaterialFile m where m.registration = r and m.type = 'payment_proof')))",
            countQuery = "select count(r) " +
            "from Registration r " +
            "join r.institution i " +
            "left join r.applicant ap " +
            "where r.competition.id = :competitionId " +
            "and r.status <> com.trae.pinguan.domain.enums.RegistrationStatus.DRAFT " +
            "and (:status is null or r.status = :status) " +
            "and (:effectiveOnly = false or r.status in (" +
            "com.trae.pinguan.domain.enums.RegistrationStatus.SUBMITTED, " +
            "com.trae.pinguan.domain.enums.RegistrationStatus.APPROVED)) " +
            "and (:groupType is null or r.groupType = :groupType) " +
            "and (:groupCode is null or r.groupCode = :groupCode) " +
            "and (:projectName is null or r.projectName like concat('%', :projectName, '%')) " +
            "and (:institutionName is null or i.name like concat('%', :institutionName, '%')) " +
            "and (:methodCode is null or exists (select 1 from ActivityInfo a where a.registration = r and a.methodCode = :methodCode)) " +
            "and (:subjectTypeCode is null or exists (select 1 from ActivityInfo a where a.registration = r and a.subjectTypeCode = :subjectTypeCode)) " +
            "and (:hasPaymentProof is null or " +
            "(:hasPaymentProof = true and exists (select 1 from MaterialFile m where m.registration = r and m.type = 'payment_proof')) or " +
            "(:hasPaymentProof = false and not exists (select 1 from MaterialFile m where m.registration = r and m.type = 'payment_proof')))")
    Page<RegistrationFilterItem> filterRegistrations(@Param("competitionId") Long competitionId,
                                                     @Param("status") RegistrationStatus status,
                                                     @Param("groupType") GroupType groupType,
                                                     @Param("groupCode") String groupCode,
                                                     @Param("projectName") String projectName,
                                                     @Param("institutionName") String institutionName,
                                                     @Param("methodCode") String methodCode,
                                                     @Param("subjectTypeCode") String subjectTypeCode,
                                                     @Param("hasPaymentProof") Boolean hasPaymentProof,
                                                     @Param("effectiveOnly") boolean effectiveOnly,
                                                     Pageable pageable);
}
