package com.university.innovation.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.university.innovation.domain.College;
import com.university.innovation.domain.Role;
import com.university.innovation.domain.StudentProfile;
import com.university.innovation.domain.TeacherProfile;
import com.university.innovation.domain.UserAccount;
import com.university.innovation.dto.PasswordChangeForm;
import com.university.innovation.repository.CollegeRepository;
import com.university.innovation.repository.StudentProfileRepository;
import com.university.innovation.repository.TeacherProfileRepository;
import com.university.innovation.repository.UserAccountRepository;

@Service
public class UserAccountService {

    private final StudentProfileRepository studentProfileRepository;
    private final TeacherProfileRepository teacherProfileRepository;
    private final UserAccountRepository userAccountRepository;
    private final CollegeRepository collegeRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserService currentUserService;
    private final AuthorizationService authorizationService;
    private final String defaultPassword;

    public UserAccountService(StudentProfileRepository studentProfileRepository,
                              TeacherProfileRepository teacherProfileRepository,
                              UserAccountRepository userAccountRepository,
                              CollegeRepository collegeRepository,
                              PasswordEncoder passwordEncoder,
                              CurrentUserService currentUserService,
                              AuthorizationService authorizationService,
                              @Value("${app.default-password}") String defaultPassword) {
        this.studentProfileRepository = studentProfileRepository;
        this.teacherProfileRepository = teacherProfileRepository;
        this.userAccountRepository = userAccountRepository;
        this.collegeRepository = collegeRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentUserService = currentUserService;
        this.authorizationService = authorizationService;
        this.defaultPassword = defaultPassword;
    }

    public List<College> findAllColleges() {
        return collegeRepository.findAll();
    }

    public List<StudentProfile> searchStudents(String name, String studentNo, Long collegeId, String major) {
        UserAccount currentUser = currentUserService.getCurrentUser();
        Long scopedCollegeId = resolveCollegeScope(currentUser, collegeId);
        return studentProfileRepository.search(scopedCollegeId, normalize(name), normalize(studentNo), normalize(major));
    }

    public List<TeacherProfile> searchTeachers(String name, String employeeNo, Long collegeId, String researchArea) {
        UserAccount currentUser = currentUserService.getCurrentUser();
        Long scopedCollegeId = resolveCollegeScope(currentUser, collegeId);
        return teacherProfileRepository.search(scopedCollegeId, normalize(name), normalize(employeeNo), normalize(researchArea));
    }

    @Transactional
    public void changeOwnPassword(PasswordChangeForm form) {
        UserAccount currentUser = userAccountRepository.findById(currentUserService.getCurrentUser().getId())
            .orElseThrow(() -> new IllegalArgumentException("用户不存在"));
        if (!passwordEncoder.matches(form.getOldPassword(), currentUser.getPassword())) {
            throw new IllegalArgumentException("旧密码不正确");
        }
        if (!form.getNewPassword().equals(form.getConfirmPassword())) {
            throw new IllegalArgumentException("两次输入的新密码不一致");
        }
        currentUser.setPassword(passwordEncoder.encode(form.getNewPassword()));
        currentUser.setForcePasswordChange(false);
        userAccountRepository.save(currentUser);
    }

    @Transactional
    public void resetPassword(Long targetUserId) {
        UserAccount operator = currentUserService.getCurrentUser();
        UserAccount targetUser = userAccountRepository.findById(targetUserId)
            .orElseThrow(() -> new IllegalArgumentException("目标用户不存在"));
        authorizationService.checkManageUser(operator, targetUser);
        targetUser.setPassword(passwordEncoder.encode(defaultPassword));
        targetUser.setForcePasswordChange(true);
        userAccountRepository.save(targetUser);
    }

    public boolean isManager() {
        Role role = currentUserService.getCurrentUser().getRole();
        return role == Role.ADMIN || role == Role.COLLEGE_ADMIN;
    }

    private Long resolveCollegeScope(UserAccount currentUser, Long requestedCollegeId) {
        if (authorizationService.isAdmin(currentUser)) {
            return requestedCollegeId;
        }
        if (authorizationService.isCollegeAdmin(currentUser) && currentUser.getCollege() != null) {
            return currentUser.getCollege().getId();
        }
        throw new IllegalArgumentException("无权执行账户查询");
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
