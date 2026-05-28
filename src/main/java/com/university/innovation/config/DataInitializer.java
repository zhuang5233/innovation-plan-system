package com.university.innovation.config;

import java.time.LocalDateTime;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.university.innovation.domain.ClosureApplication;
import com.university.innovation.domain.ClosureStatus;
import com.university.innovation.domain.College;
import com.university.innovation.domain.Project;
import com.university.innovation.domain.ProjectMember;
import com.university.innovation.domain.ProjectStage;
import com.university.innovation.domain.Role;
import com.university.innovation.domain.StudentProfile;
import com.university.innovation.domain.TeacherProfile;
import com.university.innovation.domain.UserAccount;
import com.university.innovation.repository.ClosureApplicationRepository;
import com.university.innovation.repository.CollegeRepository;
import com.university.innovation.repository.ProjectMemberRepository;
import com.university.innovation.repository.ProjectRepository;
import com.university.innovation.repository.StudentProfileRepository;
import com.university.innovation.repository.TeacherProfileRepository;
import com.university.innovation.repository.UserAccountRepository;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner seedData(CollegeRepository collegeRepository,
                               UserAccountRepository userAccountRepository,
                               StudentProfileRepository studentProfileRepository,
                               TeacherProfileRepository teacherProfileRepository,
                               ProjectRepository projectRepository,
                               ProjectMemberRepository projectMemberRepository,
                               ClosureApplicationRepository closureApplicationRepository,
                               PasswordEncoder passwordEncoder) {
        return args -> {
            if (userAccountRepository.count() > 0) {
                return;
            }

            College computerCollege = saveCollege(collegeRepository, "CS", "计算机学院");
            College businessCollege = saveCollege(collegeRepository, "BA", "经济管理学院");

            UserAccount admin = saveUser(userAccountRepository, passwordEncoder, "admin", "系统管理员", Role.ADMIN, null);
            saveUser(userAccountRepository, passwordEncoder, "csadmin", "计算机学院管理员", Role.COLLEGE_ADMIN, computerCollege);
            saveUser(userAccountRepository, passwordEncoder, "bizadmin", "经管学院管理员", Role.COLLEGE_ADMIN, businessCollege);
            UserAccount teacherLiUser = saveUser(userAccountRepository, passwordEncoder, "t_li", "李老师", Role.TEACHER, computerCollege);
            UserAccount teacherWangUser = saveUser(userAccountRepository, passwordEncoder, "t_wang", "王老师", Role.TEACHER, businessCollege);
            UserAccount studentZhangUser = saveUser(userAccountRepository, passwordEncoder, "s_zhangsan", "张三", Role.STUDENT, computerCollege);
            UserAccount studentLiUser = saveUser(userAccountRepository, passwordEncoder, "s_lisi", "李四", Role.STUDENT, computerCollege);
            UserAccount studentWangUser = saveUser(userAccountRepository, passwordEncoder, "s_wangwu", "王五", Role.STUDENT, businessCollege);
            UserAccount studentZhaoUser = saveUser(userAccountRepository, passwordEncoder, "s_zhaoliu", "赵六", Role.STUDENT, businessCollege);

            TeacherProfile teacherLi = saveTeacher(teacherProfileRepository, teacherLiUser, "T2026001", "人工智能与教育数据分析", "副教授");
            TeacherProfile teacherWang = saveTeacher(teacherProfileRepository, teacherWangUser, "T2026002", "数字经济与创新管理", "讲师");
            StudentProfile zhangsan = saveStudent(studentProfileRepository, studentZhangUser, "20260001", "软件工程", "2023");
            StudentProfile lisi = saveStudent(studentProfileRepository, studentLiUser, "20260002", "计算机科学与技术", "2023");
            StudentProfile wangwu = saveStudent(studentProfileRepository, studentWangUser, "20260003", "工商管理", "2022");
            StudentProfile zhaoliu = saveStudent(studentProfileRepository, studentZhaoUser, "20260004", "市场营销", "2022");

            Project projectA = saveProject(projectRepository, "DCX2026-001", "基于视觉识别的实验室安全巡检平台", "创新训练", "国家级",
                "围绕实验室安全巡检场景构建轻量识别平台。", ProjectStage.ACTIVE, computerCollege, zhangsan, teacherLi);
            Project projectB = saveProject(projectRepository, "DCX2026-002", "面向新生科创社群的智能问答助手", "创业训练", "省级",
                "构建服务新生科创社群的智能问答助手与知识库。", ProjectStage.CLOSURE_SUBMITTED, computerCollege, lisi, teacherLi);
            Project projectC = saveProject(projectRepository, "DCX2026-003", "校园文创数字化营销策略研究", "创新训练", "校级",
                "探索校园文创产品线上线下联动营销策略。", ProjectStage.ACTIVE, businessCollege, wangwu, teacherWang);

            saveMember(projectMemberRepository, projectA, lisi, "核心开发");
            saveMember(projectMemberRepository, projectB, zhangsan, "测试与运维");
            saveMember(projectMemberRepository, projectC, zhaoliu, "数据调研");

            ClosureApplication submittedApplication = new ClosureApplication();
            submittedApplication.setProject(projectB);
            submittedApplication.setApplicant(lisi);
            submittedApplication.setStatus(ClosureStatus.SUBMITTED);
            submittedApplication.setConclusionSummary("已完成问答助手原型、知识库清洗和校园问卷验证。");
            submittedApplication.setAchievements("形成原型系统 1 套、调查报告 1 份、软著材料 1 套。");
            submittedApplication.setSubmittedAt(LocalDateTime.now().minusDays(2));
            submittedApplication.setLastSavedAt(LocalDateTime.now().minusDays(2));
            projectB.setClosureApplication(submittedApplication);
            closureApplicationRepository.save(submittedApplication);

            admin.setForcePasswordChange(false);
            userAccountRepository.save(admin);
        };
    }

    private College saveCollege(CollegeRepository repository, String code, String name) {
        College college = new College();
        college.setCode(code);
        college.setName(name);
        return repository.save(college);
    }

    private UserAccount saveUser(UserAccountRepository repository,
                                 PasswordEncoder passwordEncoder,
                                 String username,
                                 String displayName,
                                 Role role,
                                 College college) {
        UserAccount user = new UserAccount();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode("Init@123456"));
        user.setDisplayName(displayName);
        user.setRole(role);
        user.setCollege(college);
        user.setForcePasswordChange(role != Role.ADMIN);
        return repository.save(user);
    }

    private TeacherProfile saveTeacher(TeacherProfileRepository repository,
                                       UserAccount user,
                                       String employeeNo,
                                       String researchArea,
                                       String title) {
        TeacherProfile profile = new TeacherProfile();
        profile.setUser(user);
        profile.setEmployeeNo(employeeNo);
        profile.setResearchArea(researchArea);
        profile.setTitle(title);
        return repository.save(profile);
    }

    private StudentProfile saveStudent(StudentProfileRepository repository,
                                       UserAccount user,
                                       String studentNo,
                                       String major,
                                       String grade) {
        StudentProfile profile = new StudentProfile();
        profile.setUser(user);
        profile.setStudentNo(studentNo);
        profile.setMajor(major);
        profile.setGrade(grade);
        return repository.save(profile);
    }

    private Project saveProject(ProjectRepository repository,
                                String code,
                                String title,
                                String category,
                                String level,
                                String description,
                                ProjectStage stage,
                                College college,
                                StudentProfile leader,
                                TeacherProfile advisor) {
        Project project = new Project();
        project.setCode(code);
        project.setTitle(title);
        project.setCategory(category);
        project.setLevel(level);
        project.setDescription(description);
        project.setStage(stage);
        project.setCollege(college);
        project.setLeader(leader);
        project.setAdvisor(advisor);
        return repository.save(project);
    }

    private void saveMember(ProjectMemberRepository repository, Project project, StudentProfile student, String duty) {
        ProjectMember member = new ProjectMember();
        member.setProject(project);
        member.setStudent(student);
        member.setDuty(duty);
        repository.save(member);
    }
}
