package com.university.innovation.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.university.innovation.domain.College;
import com.university.innovation.domain.Role;
import com.university.innovation.domain.StudentProfile;
import com.university.innovation.domain.UserAccount;
import com.university.innovation.dto.CollegeAdminForm;
import com.university.innovation.dto.StudentImportForm;
import com.university.innovation.repository.CollegeRepository;
import com.university.innovation.repository.StudentProfileRepository;
import com.university.innovation.repository.UserAccountRepository;

@Service
public class AccountManagementService {

    private final UserAccountRepository userAccountRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final CollegeRepository collegeRepository;
    private final PasswordEncoder passwordEncoder;

    public AccountManagementService(UserAccountRepository userAccountRepository,
                                   StudentProfileRepository studentProfileRepository,
                                   CollegeRepository collegeRepository,
                                   PasswordEncoder passwordEncoder) {
        this.userAccountRepository = userAccountRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.collegeRepository = collegeRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserAccount createCollegeAdmin(CollegeAdminForm form) {
        if (userAccountRepository.findByUsername(form.getUsername()).isPresent()) {
            throw new IllegalArgumentException("账号已存在");
        }
        College college = collegeRepository.findById(form.getCollegeId())
            .orElseThrow(() -> new IllegalArgumentException("学院不存在"));
        UserAccount user = new UserAccount();
        user.setUsername(form.getUsername());
        user.setPassword(passwordEncoder.encode(form.getInitialPassword()));
        user.setDisplayName(form.getDisplayName());
        user.setRole(Role.COLLEGE_ADMIN);
        user.setCollege(college);
        user.setForcePasswordChange(true);
        return userAccountRepository.save(user);
    }

    @Transactional
    public ImportResult importStudents(List<StudentImportForm> rows) {
        List<String> successes = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            StudentImportForm row = rows.get(i);
            int line = i + 2;
            try {
                if (userAccountRepository.findByUsername(generateStudentUsername(row.getStudentNo())).isPresent()) {
                    errors.add("第 " + line + " 行：学号 " + row.getStudentNo() + " 已存在，跳过");
                    continue;
                }
                College college = collegeRepository.findById(row.getCollegeId())
                    .orElseThrow(() -> new IllegalArgumentException("学院不存在"));
                String username = generateStudentUsername(row.getStudentNo());
                String password = row.getInitialPassword() != null && !row.getInitialPassword().isBlank()
                    ? row.getInitialPassword() : "Init@123456";
                UserAccount user = new UserAccount();
                user.setUsername(username);
                user.setPassword(passwordEncoder.encode(password));
                user.setDisplayName(row.getDisplayName());
                user.setRole(Role.STUDENT);
                user.setCollege(college);
                user.setForcePasswordChange(true);
                user = userAccountRepository.save(user);
                StudentProfile profile = new StudentProfile();
                profile.setUser(user);
                profile.setStudentNo(row.getStudentNo());
                profile.setMajor(row.getMajor());
                profile.setGrade(row.getGrade() == null ? "" : row.getGrade());
                studentProfileRepository.save(profile);
                successes.add("第 " + line + " 行：成功导入学生 " + row.getDisplayName() + " (" + row.getStudentNo() + ")");
            } catch (Exception ex) {
                errors.add("第 " + line + " 行：" + ex.getMessage());
            }
        }
        return new ImportResult(successes, errors);
    }

    private String generateStudentUsername(String studentNo) {
        return "s_" + studentNo.trim().toLowerCase();
    }

    public record ImportResult(List<String> successes, List<String> errors) {
        public int totalProcessed() {
            return successes.size() + errors.size();
        }
        public int successCount() {
            return successes.size();
        }
        public int errorCount() {
            return errors.size();
        }
    }
}
