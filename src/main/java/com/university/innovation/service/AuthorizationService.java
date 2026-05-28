package com.university.innovation.service;

import org.springframework.stereotype.Service;

import com.university.innovation.domain.College;
import com.university.innovation.domain.Project;
import com.university.innovation.domain.Role;
import com.university.innovation.domain.UserAccount;

@Service
public class AuthorizationService {

    public boolean isAdmin(UserAccount user) {
        return user.getRole() == Role.ADMIN;
    }

    public boolean isCollegeAdmin(UserAccount user) {
        return user.getRole() == Role.COLLEGE_ADMIN;
    }

    public void checkManageCollege(UserAccount operator, College targetCollege) {
        if (isAdmin(operator)) {
            return;
        }
        if (!isCollegeAdmin(operator) || operator.getCollege() == null || targetCollege == null
            || !operator.getCollege().getId().equals(targetCollege.getId())) {
            throw new IllegalArgumentException("无权访问目标学院数据");
        }
    }

    public void checkManageProject(UserAccount operator, Project project) {
        checkManageCollege(operator, project.getCollege());
    }

    public void checkManageUser(UserAccount operator, UserAccount targetUser) {
        if (targetUser.getRole() == Role.ADMIN && !isAdmin(operator)) {
            throw new IllegalArgumentException("无权重置该账户密码");
        }
        checkManageCollege(operator, targetUser.getCollege());
    }
}
