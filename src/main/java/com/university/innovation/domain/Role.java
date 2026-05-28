package com.university.innovation.domain;

public enum Role {
    ADMIN("校级管理员"),
    COLLEGE_ADMIN("二级学院管理员"),
    TEACHER("教师"),
    STUDENT("学生");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public String getAuthority() {
        return "ROLE_" + name();
    }
}
