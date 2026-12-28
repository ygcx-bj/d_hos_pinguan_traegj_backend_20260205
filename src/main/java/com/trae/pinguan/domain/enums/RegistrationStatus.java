package com.trae.pinguan.domain.enums;

public enum RegistrationStatus {
    DRAFT,
    SUBMITTED,
    RETURNED,
    APPROVED;

    /** 有效报名：可参与分组和评审分配（草稿、退回未重提的不算） */
    public boolean isEffective() {
        return this == SUBMITTED || this == APPROVED;
    }
}
