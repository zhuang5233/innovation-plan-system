package com.university.innovation.domain;

public enum MaterialType {
    REPORT("结题报告"),
    ACHIEVEMENT("成果证明"),
    PAPER_OR_PATENT("论文/专利"),
    BUDGET("经费使用材料"),
    OTHER("其他材料");

    private final String label;

    MaterialType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
