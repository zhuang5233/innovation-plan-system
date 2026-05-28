package com.university.innovation.domain;

public enum ClosureStatus {
    DRAFT("草稿"),
    SUBMITTED("已提交"),
    APPROVED("审核通过"),
    REJECTED("退回修改");

    private final String label;

    ClosureStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
