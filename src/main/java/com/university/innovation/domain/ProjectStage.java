package com.university.innovation.domain;

public enum ProjectStage {
    DECLARED("申报中"),
    APPROVED("已立项"),
    ACTIVE("执行中"),
    CLOSURE_SUBMITTED("结题待审"),
    COMPLETED("已结题"),
    EXCEPTION("异常项目");

    private final String label;

    ProjectStage(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
