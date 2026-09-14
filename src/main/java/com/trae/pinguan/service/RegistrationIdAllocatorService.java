package com.trae.pinguan.service;

import com.trae.pinguan.domain.entity.Competition;
import com.trae.pinguan.domain.entity.SystemSetting;
import com.trae.pinguan.repository.RegistrationRepository;
import com.trae.pinguan.repository.SystemSettingRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 正式报名项目编号分配：{YYYY}{NNNN}（8 位）。
 * <p>
 * 按赛事独立递增；序号以该赛事下已存在的同届编号为准（删除后不会跳号浪费），
 * 并通过 system_settings 行级锁（SELECT FOR UPDATE）保证并发提交不重复。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RegistrationIdAllocatorService {
    private static final int MAX_SEQ = 9999;
    private static final String SEQ_KEY_PREFIX = "regSeq_comp_";

    private final SystemSettingRepository systemSettingRepository;
    private final RegistrationRepository registrationRepository;

    /**
     * 必须在已有事务内调用（与草稿提交同一事务）。
     */
    @Transactional
    public long allocate(Competition competition) {
        if (competition == null || competition.getId() == null) {
            throw new IllegalArgumentException("赛事不存在，无法分配项目编号");
        }
        int year = resolveYear(competition);
        long yearBase = (long) year * 10_000L;
        long competitionId = competition.getId();
        String seqKey = SEQ_KEY_PREFIX + competitionId;

        ensureSettingRowExists(seqKey);

        // 锁住该赛事序列行，同一赛事并发提交在此串行化
        SystemSetting setting = systemSettingRepository.findBySettingKeyForUpdate(seqKey)
                .orElseThrow(() -> new IllegalStateException("regSeq row missing: " + seqKey));

        long maxSeqInDb = registrationRepository
                .findMaxSequenceForCompetitionAndYear(competitionId, yearBase);
        long nextSeq = maxSeqInDb + 1;
        if (nextSeq > MAX_SEQ) {
            throw new IllegalStateException(
                    "该届赛事项目编号已达上限（" + year + String.format("%04d", MAX_SEQ) + "）");
        }

        long newId = yearBase + nextSeq;
        while (registrationRepository.existsById(newId)) {
            nextSeq++;
            if (nextSeq > MAX_SEQ) {
                throw new IllegalStateException("该届赛事项目编号已达上限");
            }
            newId = yearBase + nextSeq;
        }

        setting.setSettingValue(String.valueOf(nextSeq));
        setting.setUpdatedAt(LocalDateTime.now());
        systemSettingRepository.save(setting);

        log.info("分配项目编号 competitionId={} year={} seq={} id={}",
                competitionId, year, nextSeq, newId);
        return newId;
    }

    private int resolveYear(Competition competition) {
        if (competition.getRegisterStart() != null) {
            return competition.getRegisterStart().getYear();
        }
        if (competition.getCreatedAt() != null) {
            return competition.getCreatedAt().getYear();
        }
        return LocalDate.now().getYear();
    }

    private void ensureSettingRowExists(String seqKey) {
        if (systemSettingRepository.findBySettingKey(seqKey).isPresent()) {
            return;
        }
        SystemSetting init = SystemSetting.builder()
                .settingKey(seqKey)
                .settingValue("0")
                .updatedAt(LocalDateTime.now())
                .build();
        try {
            systemSettingRepository.saveAndFlush(init);
        } catch (Exception ignored) {
            // 并发初始化时可能触发唯一键冲突，忽略后由 FOR UPDATE 路径继续
        }
    }
}
