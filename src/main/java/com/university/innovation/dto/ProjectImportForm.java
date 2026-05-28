package com.university.innovation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class ProjectImportForm {

    @NotBlank(message = "项目编号不能为空")
    private String code;

    @NotBlank(message = "项目名称不能为空")
    private String title;

    @NotBlank(message = "项目类别不能为空")
    private String category;

    @NotBlank(message = "项目级别不能为空")
    private String level;

    @NotBlank(message = "项目简介不能为空")
    private String description;

    @NotBlank(message = "负责人学号不能为空")
    private String leaderStudentNo;

    @NotBlank(message = "指导教师工号不能为空")
    private String advisorEmployeeNo;

    @NotNull(message = "所属学院不能为空")
    private Long collegeId;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
        this.level = level;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getLeaderStudentNo() {
        return leaderStudentNo;
    }

    public void setLeaderStudentNo(String leaderStudentNo) {
        this.leaderStudentNo = leaderStudentNo;
    }

    public String getAdvisorEmployeeNo() {
        return advisorEmployeeNo;
    }

    public void setAdvisorEmployeeNo(String advisorEmployeeNo) {
        this.advisorEmployeeNo = advisorEmployeeNo;
    }

    public Long getCollegeId() {
        return collegeId;
    }

    public void setCollegeId(Long collegeId) {
        this.collegeId = collegeId;
    }
}
