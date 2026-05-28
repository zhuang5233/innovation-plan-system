package com.university.innovation.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.university.innovation.domain.ClosureApplication;
import com.university.innovation.domain.ClosureAttachment;
import com.university.innovation.domain.ClosureStatus;
import com.university.innovation.domain.Project;
import com.university.innovation.dto.ClosureForm;
import com.university.innovation.service.ClosureService;
import com.university.innovation.service.ProjectService;
import com.university.innovation.service.StorageService;

@Controller
public class ClosureController {

    private final ProjectService projectService;
    private final ClosureService closureService;
    private final StorageService storageService;

    public ClosureController(ProjectService projectService,
                             ClosureService closureService,
                             StorageService storageService) {
        this.projectService = projectService;
        this.closureService = closureService;
        this.storageService = storageService;
    }

    @GetMapping("/closures/new")
    public String closureForm(@RequestParam(required = false) Long projectId, Model model) {
        List<Project> eligibleProjects = projectService.getEligibleProjectsForStudent();
        Project selectedProject = resolveSelectedProject(eligibleProjects, projectId);
        ClosureApplication application = selectedProject == null ? null : closureService.findByProjectId(selectedProject.getId());
        ClosureForm form = new ClosureForm();
        if (selectedProject != null) {
            form.setProjectId(selectedProject.getId());
        }
        if (application != null) {
            form.setProjectExecutionSummary(application.getConclusionSummary());
            form.setResearchSummary(application.getAchievements());
            form.setBudgetUsage(application.getBudgetUsage());
        }
        model.addAttribute("eligibleProjects", eligibleProjects);
        model.addAttribute("selectedProject", selectedProject);
        model.addAttribute("application", application);
        model.addAttribute("closureForm", form);
        model.addAttribute("editable", application == null
            || application.getStatus() == ClosureStatus.DRAFT
            || application.getStatus() == ClosureStatus.REJECTED);
        return "closures/form";
    }

    @PostMapping("/closures/save-draft")
    public String saveDraft(ClosureForm closureForm,
                            @RequestParam(required = false) MultipartFile[] reportFiles,
                            @RequestParam(required = false) MultipartFile[] achievementFiles,
                            @RequestParam(required = false) MultipartFile[] paperFiles,
                            @RequestParam(required = false) MultipartFile[] budgetFiles,
                            RedirectAttributes redirectAttributes) {
        try {
            closureService.saveDraft(closureForm, reportFiles, achievementFiles, paperFiles, budgetFiles);
            redirectAttributes.addFlashAttribute("successMessage", "结题草稿已保存");
            return "redirect:/closures/new?projectId=" + closureForm.getProjectId();
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/closures/new" + (closureForm.getProjectId() != null ? "?projectId=" + closureForm.getProjectId() : "");
        }
    }

    @PostMapping("/closures/submit")
    public String submit(ClosureForm closureForm,
                         @RequestParam(required = false) MultipartFile[] reportFiles,
                         @RequestParam(required = false) MultipartFile[] achievementFiles,
                         @RequestParam(required = false) MultipartFile[] paperFiles,
                         @RequestParam(required = false) MultipartFile[] budgetFiles,
                         RedirectAttributes redirectAttributes) {
        try {
            closureService.submit(closureForm, reportFiles, achievementFiles, paperFiles, budgetFiles);
            redirectAttributes.addFlashAttribute("successMessage", "结题申请已提交，提交后不可自行撤回");
            return "redirect:/closures/new?projectId=" + closureForm.getProjectId();
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/closures/new" + (closureForm.getProjectId() != null ? "?projectId=" + closureForm.getProjectId() : "");
        }
    }

    @GetMapping("/closures/attachments/{attachmentId}")
    public ResponseEntity<ByteArrayResource> download(@PathVariable Long attachmentId) throws IOException {
        ClosureAttachment attachment = closureService.getAttachmentForDownload(attachmentId);
        byte[] content = Files.readAllBytes(storageService.load(attachment.getStoragePath()));
        ByteArrayResource resource = new ByteArrayResource(content);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                .filename(attachment.getOriginalFilename())
                .build().toString())
            .contentLength(content.length)
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .body(resource);
    }

    private Project resolveSelectedProject(List<Project> eligibleProjects, Long projectId) {
        if (eligibleProjects.isEmpty()) {
            return null;
        }
        if (projectId == null) {
            return eligibleProjects.get(0);
        }
        return eligibleProjects.stream()
            .filter(project -> project.getId().equals(projectId))
            .findFirst()
            .orElse(eligibleProjects.get(0));
    }
}
