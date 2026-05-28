package com.university.innovation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class ClosureForm {

    @NotNull(message = "请选择项目")
    private Long projectId;

    @NotBlank(message = "请填写项目执行情况简介")
    private String projectExecutionSummary;

    @NotBlank(message = "请填写研究总结报告")
    private String researchSummary;

    @NotBlank(message = "请填写经费使用情况")
    private String budgetUsage;

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public String getProjectExecutionSummary() {
        return projectExecutionSummary;
    }

    public void setProjectExecutionSummary(String projectExecutionSummary) {
        this.projectExecutionSummary = projectExecutionSummary;
    }

    public String getResearchSummary() {
        return researchSummary;
    }

    public void setResearchSummary(String researchSummary) {
        this.researchSummary = researchSummary;
    }

    public String getBudgetUsage() {
        return budgetUsage;
    }

    public void setBudgetUsage(String budgetUsage) {
        this.budgetUsage = budgetUsage;
    }
}
