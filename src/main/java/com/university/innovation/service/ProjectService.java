package com.university.innovation.service;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.university.innovation.domain.ClosureApplication;
import com.university.innovation.domain.ClosureStatus;
import com.university.innovation.domain.Project;
import com.university.innovation.domain.ProjectStage;
import com.university.innovation.domain.Role;
import com.university.innovation.domain.StudentProfile;
import com.university.innovation.domain.UserAccount;
import com.university.innovation.repository.ProjectMemberRepository;
import com.university.innovation.repository.ProjectRepository;
import com.university.innovation.repository.StudentProfileRepository;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final CurrentUserService currentUserService;
    private final AuthorizationService authorizationService;

    public ProjectService(ProjectRepository projectRepository,
                          StudentProfileRepository studentProfileRepository,
                          ProjectMemberRepository projectMemberRepository,
                          CurrentUserService currentUserService,
                          AuthorizationService authorizationService) {
        this.projectRepository = projectRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.currentUserService = currentUserService;
        this.authorizationService = authorizationService;
    }

    public List<Project> searchManagedProjects(String title, Long collegeId, ProjectStage stage) {
        UserAccount currentUser = currentUserService.getCurrentUser();
        Long scopedCollegeId = authorizationService.isAdmin(currentUser)
            ? collegeId
            : currentUser.getCollege().getId();
        return projectRepository.searchManagedProjects(scopedCollegeId, normalize(title), stage);
    }

    public List<Project> getEligibleProjectsForStudent() {
        StudentProfile student = currentStudent();
        return projectRepository.findEligibleProjects(student.getId(), List.of(
            ProjectStage.APPROVED,
            ProjectStage.ACTIVE,
            ProjectStage.CLOSURE_SUBMITTED));
    }

    public Project getProjectForStudentClosure(Long projectId) {
        Project project = projectRepository.findById(projectId)
            .orElseThrow(() -> new IllegalArgumentException("项目不存在"));
        StudentProfile student = currentStudent();
        boolean canAccess = project.getLeader().getId().equals(student.getId())
            || projectMemberRepository.existsByProjectIdAndStudentId(projectId, student.getId());
        if (!canAccess) {
            throw new IllegalArgumentException("只能对本人主持或参与的项目发起结题");
        }
        return project;
    }

    @Transactional
    public void updateProjectStage(Long projectId, ProjectStage stage) {
        UserAccount operator = currentUserService.getCurrentUser();
        Project project = projectRepository.findById(projectId)
            .orElseThrow(() -> new IllegalArgumentException("项目不存在"));
        authorizationService.checkManageProject(operator, project);
        project.setStage(stage);
        projectRepository.save(project);
    }

    @Transactional
    public void deleteProject(Long projectId) {
        UserAccount operator = currentUserService.getCurrentUser();
        if (operator.getRole() != Role.ADMIN) {
            throw new IllegalArgumentException("仅校级管理员可删除项目");
        }
        projectRepository.deleteById(projectId);
    }

    public byte[] exportProjects(List<Project> projects) {
        StringBuilder builder = new StringBuilder();
        builder.append("项目编号,项目名称,学院,负责人,指导教师,项目阶段,结题状态\n");
        for (Project project : projects) {
            ClosureApplication application = project.getClosureApplication();
            String closureStatus = application == null ? "未发起" : application.getStatus().getLabel();
            builder.append(csv(project.getCode())).append(',')
                .append(csv(project.getTitle())).append(',')
                .append(csv(project.getCollege().getName())).append(',')
                .append(csv(project.getLeaderName())).append(',')
                .append(csv(project.getAdvisorName())).append(',')
                .append(csv(project.getStage().getLabel())).append(',')
                .append(csv(closureStatus)).append('\n');
        }
        return builder.toString().getBytes(StandardCharsets.UTF_8);
    }

    public long countPendingClosures(List<Project> projects) {
        return projects.stream()
            .map(Project::getClosureApplication)
            .filter(application -> application != null && application.getStatus() == ClosureStatus.SUBMITTED)
            .count();
    }

    private StudentProfile currentStudent() {
        UserAccount currentUser = currentUserService.getCurrentUser();
        return studentProfileRepository.findByUserId(currentUser.getId())
            .orElseThrow(() -> new IllegalArgumentException("学生档案不存在"));
    }

    private String csv(String value) {
        String safe = value == null ? "" : value.replace("\"", "\"\"");
        return '"' + safe + '"';
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
