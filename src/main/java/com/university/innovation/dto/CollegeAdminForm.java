package com.university.innovation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CollegeAdminForm {

    @NotBlank(message = "请输入账号")
    @Size(min = 3, max = 32, message = "账号长度在 3-32 位之间")
    private String username;

    @NotBlank(message = "请输入姓名")
    private String displayName;

    @NotNull(message = "请选择所属学院")
    private Long collegeId;

    @NotBlank(message = "请设置初始密码")
    @Size(min = 8, message = "密码至少 8 位")
    private String initialPassword;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public Long getCollegeId() {
        return collegeId;
    }

    public void setCollegeId(Long collegeId) {
        this.collegeId = collegeId;
    }

    public String getInitialPassword() {
        return initialPassword;
    }

    public void setInitialPassword(String initialPassword) {
        this.initialPassword = initialPassword;
    }
}
