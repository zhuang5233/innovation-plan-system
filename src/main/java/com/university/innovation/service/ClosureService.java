package com.university.innovation.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.university.innovation.domain.ClosureApplication;
import com.university.innovation.domain.ClosureAttachment;
import com.university.innovation.domain.ClosureStatus;
import com.university.innovation.domain.MaterialType;
import com.university.innovation.domain.Project;
import com.university.innovation.domain.ProjectStage;
import com.university.innovation.domain.StudentProfile;
import com.university.innovation.domain.UserAccount;
import com.university.innovation.dto.ClosureForm;
import com.university.innovation.repository.ClosureApplicationRepository;
import com.university.innovation.repository.ClosureAttachmentRepository;
import com.university.innovation.repository.ProjectRepository;
import com.university.innovation.repository.StudentProfileRepository;

@Service
public class ClosureService {

    private final ClosureApplicationRepository closureApplicationRepository;
    private final ClosureAttachmentRepository closureAttachmentRepository;
    private final ProjectRepository projectRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final ProjectService projectService;
    private final CurrentUserService currentUserService;
    private final AuthorizationService authorizationService;
    private final StorageService storageService;

    public ClosureService(ClosureApplicationRepository closureApplicationRepository,
                          ClosureAttachmentRepository closureAttachmentRepository,
                          ProjectRepository projectRepository,
                          StudentProfileRepository studentProfileRepository,
                          ProjectService projectService,
                          CurrentUserService currentUserService,
                          AuthorizationService authorizationService,
                          StorageService storageService) {
        this.closureApplicationRepository = closureApplicationRepository;
        this.closureAttachmentRepository = closureAttachmentRepository;
        this.projectRepository = projectRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.projectService = projectService;
        this.currentUserService = currentUserService;
        this.authorizationService = authorizationService;
        this.storageService = storageService;
    }

    public ClosureApplication findByProjectId(Long projectId) {
        return projectId == null ? null : closureApplicationRepository.findByProjectId(projectId).orElse(null);
    }

    @Transactional
    public void saveDraft(ClosureForm form,
                          MultipartFile[] reportFiles,
                          MultipartFile[] achievementFiles,
                          MultipartFile[] paperFiles,
                          MultipartFile[] budgetFiles) {
        ClosureApplication application = prepareEditableApplication(form);
        application.setConclusionSummary(form.getProjectExecutionSummary().trim());
        application.setAchievements(form.getResearchSummary().trim());
        application.setBudgetUsage(form.getBudgetUsage() == null ? null : form.getBudgetUsage().trim());
        application.setStatus(ClosureStatus.DRAFT);
        application.setLastSavedAt(LocalDateTime.now());
        appendFiles(application, reportFiles, MaterialType.REPORT);
        appendFiles(application, achievementFiles, MaterialType.ACHIEVEMENT);
        appendFiles(application, paperFiles, MaterialType.PAPER_OR_PATENT);
        appendFiles(application, budgetFiles, MaterialType.BUDGET);
        closureApplicationRepository.save(application);
    }

    @Transactional
    public void submit(ClosureForm form,
                       MultipartFile[] reportFiles,
                       MultipartFile[] achievementFiles,
                       MultipartFile[] paperFiles,
                       MultipartFile[] budgetFiles) {
        ClosureApplication application = prepareEditableApplication(form);
        application.setConclusionSummary(form.getProjectExecutionSummary().trim());
        application.setAchievements(form.getResearchSummary().trim());
        application.setBudgetUsage(form.getBudgetUsage() == null ? null : form.getBudgetUsage().trim());
        application.setStatus(ClosureStatus.SUBMITTED);
        application.setSubmittedAt(LocalDateTime.now());
        application.setLastSavedAt(LocalDateTime.now());
        appendFiles(application, reportFiles, MaterialType.REPORT);
        appendFiles(application, achievementFiles, MaterialType.ACHIEVEMENT);
        appendFiles(application, paperFiles, MaterialType.PAPER_OR_PATENT);
        appendFiles(application, budgetFiles, MaterialType.BUDGET);
        application.getProject().setStage(ProjectStage.CLOSURE_SUBMITTED);
        closureApplicationRepository.save(application);
    }

    @Transactional
    public void review(Long applicationId, boolean approve, String comment) {
        UserAccount operator = currentUserService.getCurrentUser();
        ClosureApplication application = closureApplicationRepository.findById(applicationId)
            .orElseThrow(() -> new IllegalArgumentException("结题申请不存在"));
        authorizationService.checkManageProject(operator, application.getProject());
        application.setAuditComment(comment == null ? null : comment.trim());
        application.setStatus(approve ? ClosureStatus.APPROVED : ClosureStatus.REJECTED);
        application.getProject().setStage(approve ? ProjectStage.COMPLETED : ProjectStage.ACTIVE);
        closureApplicationRepository.save(application);
        projectRepository.save(application.getProject());
    }

    public ClosureAttachment getAttachmentForDownload(Long attachmentId) {
        UserAccount currentUser = currentUserService.getCurrentUser();
        ClosureAttachment attachment = closureAttachmentRepository.findById(attachmentId)
            .orElseThrow(() -> new IllegalArgumentException("附件不存在"));
        Project project = attachment.getApplication().getProject();
        if (currentUser.getRole() == com.university.innovation.domain.Role.STUDENT) {
            StudentProfile student = currentStudent();
            boolean canAccess = project.getLeader().getId().equals(student.getId())
                || project.getClosureApplication().getApplicant().getId().equals(student.getId());
            if (!canAccess) {
                throw new IllegalArgumentException("无权下载该附件");
            }
        } else {
            authorizationService.checkManageProject(currentUser, project);
        }
        return attachment;
    }

    private ClosureApplication prepareEditableApplication(ClosureForm form) {
        if (form.getProjectId() == null || blank(form.getProjectExecutionSummary()) || blank(form.getResearchSummary())) {
            throw new IllegalArgumentException("请完整填写项目执行情况简介与研究总结报告");
        }
        Project project = projectService.getProjectForStudentClosure(form.getProjectId());
        if (project.getStage() == ProjectStage.COMPLETED || project.getStage() == ProjectStage.EXCEPTION) {
            throw new IllegalArgumentException("当前项目状态不允许结题填报");
        }
        ClosureApplication application = closureApplicationRepository.findByProjectId(project.getId()).orElse(null);
        if (application == null) {
            application = new ClosureApplication();
            application.setProject(project);
            application.setApplicant(currentStudent());
            project.setClosureApplication(application);
        } else if (application.getStatus() == ClosureStatus.SUBMITTED || application.getStatus() == ClosureStatus.APPROVED) {
            throw new IllegalArgumentException("提交后的结题申请不可由学生撤回或修改");
        }
        return application;
    }

    private void appendFiles(ClosureApplication application, MultipartFile[] files, MaterialType type) {
        if (files == null) {
            return;
        }
        for (MultipartFile file : files) {
            if (file == null || file.isEmpty()) {
                continue;
            }
            StorageService.StoredFile storedFile = storageService.store(file);
            ClosureAttachment attachment = new ClosureAttachment();
            attachment.setApplication(application);
            attachment.setMaterialType(type);
            attachment.setOriginalFilename(storedFile.originalFilename());
            attachment.setStoredFilename(storedFile.storedFilename());
            attachment.setStoragePath(storedFile.storagePath());
            application.getAttachments().add(attachment);
        }
    }

    private StudentProfile currentStudent() {
        return studentProfileRepository.findByUserId(currentUserService.getCurrentUser().getId())
            .orElseThrow(() -> new IllegalArgumentException("学生档案不存在"));
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
