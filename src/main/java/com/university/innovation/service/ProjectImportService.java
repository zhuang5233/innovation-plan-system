package com.university.innovation.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.university.innovation.domain.College;
import com.university.innovation.domain.Project;
import com.university.innovation.domain.ProjectStage;
import com.university.innovation.domain.ProjectMember;
import com.university.innovation.domain.Role;
import com.university.innovation.domain.StudentProfile;
import com.university.innovation.domain.TeacherProfile;
import com.university.innovation.domain.UserAccount;
import com.university.innovation.dto.ProjectImportForm;
import com.university.innovation.repository.CollegeRepository;
import com.university.innovation.repository.ProjectMemberRepository;
import com.university.innovation.repository.ProjectRepository;
import com.university.innovation.repository.StudentProfileRepository;
import com.university.innovation.repository.TeacherProfileRepository;
import com.university.innovation.repository.UserAccountRepository;

@Service
public class ProjectImportService {

    private final ProjectRepository projectRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final TeacherProfileRepository teacherProfileRepository;
    private final UserAccountRepository userAccountRepository;
    private final CollegeRepository collegeRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final PasswordEncoder passwordEncoder;

    public ProjectImportService(ProjectRepository projectRepository,
                                StudentProfileRepository studentProfileRepository,
                                TeacherProfileRepository teacherProfileRepository,
                                UserAccountRepository userAccountRepository,
                                CollegeRepository collegeRepository,
                                ProjectMemberRepository projectMemberRepository,
                                PasswordEncoder passwordEncoder) {
        this.projectRepository = projectRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.teacherProfileRepository = teacherProfileRepository;
        this.userAccountRepository = userAccountRepository;
        this.collegeRepository = collegeRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public ImportResult importProjects(List<ProjectImportForm> rows) {
        List<String> successes = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            ProjectImportForm row = rows.get(i);
            int line = i + 2;
            try {
                if (projectRepository.findAll().stream()
                        .anyMatch(p -> p.getCode().equals(row.getCode().trim()))) {
                    errors.add("第 " + line + " 行：项目编号 " + row.getCode() + " 已存在，跳过");
                    continue;
                }
                College college = collegeRepository.findById(row.getCollegeId())
                    .orElseThrow(() -> new IllegalArgumentException("学院不存在"));
                StudentProfile leader = findOrCreateStudent(
                    row.getLeaderStudentNo().trim(), college);
                TeacherProfile advisor = teacherProfileRepository.findAll().stream()
                    .filter(t -> t.getEmployeeNo().equals(row.getAdvisorEmployeeNo().trim()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("工号 " + row.getAdvisorEmployeeNo() + " 不存在"));
                Project project = new Project();
                project.setCode(row.getCode().trim());
                project.setTitle(row.getTitle().trim());
                project.setCategory(row.getCategory().trim());
                project.setLevel(row.getLevel().trim());
                project.setDescription(row.getDescription().trim());
                project.setStage(ProjectStage.APPROVED);
                project.setCollege(college);
                project.setLeader(leader);
                project.setAdvisor(advisor);
                project = projectRepository.save(project);
                ProjectMember member = new ProjectMember();
                member.setProject(project);
                member.setStudent(leader);
                member.setDuty("项目负责人");
                projectMemberRepository.save(member);
                successes.add("第 " + line + " 行：成功导入项目 " + project.getTitle() + " (" + project.getCode() + ")");
            } catch (Exception ex) {
                errors.add("第 " + line + " 行：" + ex.getMessage());
            }
        }
        return new ImportResult(successes, errors);
    }

    private StudentProfile findOrCreateStudent(String studentNo, College college) {
        return studentProfileRepository.findAll().stream()
            .filter(s -> s.getStudentNo().equals(studentNo))
            .findFirst()
            .orElseGet(() -> createStudentAccount(studentNo, college));
    }

    private StudentProfile createStudentAccount(String studentNo, College college) {
        String username = "s_" + studentNo.toLowerCase();
        UserAccount user = new UserAccount();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode("Init@123456"));
        user.setDisplayName("学生(" + studentNo + ")");
        user.setRole(Role.STUDENT);
        user.setCollege(college);
        user.setForcePasswordChange(true);
        user = userAccountRepository.save(user);
        StudentProfile profile = new StudentProfile();
        profile.setUser(user);
        profile.setStudentNo(studentNo);
        profile.setMajor("未填写");
        profile.setGrade("");
        return studentProfileRepository.save(profile);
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
