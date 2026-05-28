package com.university.innovation.controller;

import java.util.List;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.university.innovation.domain.Project;
import com.university.innovation.domain.ProjectStage;
import com.university.innovation.service.ClosureService;
import com.university.innovation.service.ProjectService;
import com.university.innovation.service.UserAccountService;

@Controller
@PreAuthorize("hasAnyRole('ADMIN','COLLEGE_ADMIN')")
public class ProjectManagementController {

    private final ProjectService projectService;
    private final ClosureService closureService;
    private final UserAccountService userAccountService;

    public ProjectManagementController(ProjectService projectService,
                                       ClosureService closureService,
                                       UserAccountService userAccountService) {
        this.projectService = projectService;
        this.closureService = closureService;
        this.userAccountService = userAccountService;
    }

    @GetMapping("/projects/manage")
    public String managePage(@RequestParam(required = false) String title,
                             @RequestParam(required = false) Long collegeId,
                             @RequestParam(required = false) ProjectStage stage,
                             Model model) {
        List<Project> projects = projectService.searchManagedProjects(title, collegeId, stage);
        model.addAttribute("projects", projects);
        model.addAttribute("title", title);
        model.addAttribute("collegeId", collegeId);
        model.addAttribute("stage", stage);
        model.addAttribute("colleges", userAccountService.findAllColleges());
        model.addAttribute("stages", ProjectStage.values());
        return "projects/manage";
    }

    @PostMapping("/projects/{projectId}/stage")
    public String updateStage(@PathVariable Long projectId,
                              @RequestParam ProjectStage stage,
                              RedirectAttributes redirectAttributes) {
        try {
            projectService.updateProjectStage(projectId, stage);
            redirectAttributes.addFlashAttribute("successMessage", "项目阶段已更新");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/projects/manage";
    }

    @PostMapping("/projects/closures/{applicationId}/review")
    public String review(@PathVariable Long applicationId,
                         @RequestParam boolean approve,
                         @RequestParam(required = false) String auditComment,
                         RedirectAttributes redirectAttributes) {
        try {
            closureService.review(applicationId, approve, auditComment);
            redirectAttributes.addFlashAttribute("successMessage", approve ? "结题审核已通过" : "结题申请已退回");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/projects/manage";
    }

    @PostMapping("/projects/{projectId}/delete")
    public String deleteProject(@PathVariable Long projectId, RedirectAttributes redirectAttributes) {
        try {
            projectService.deleteProject(projectId);
            redirectAttributes.addFlashAttribute("successMessage", "异常项目已删除");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/projects/manage";
    }

    @GetMapping("/projects/export")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) String title,
                                         @RequestParam(required = false) Long collegeId,
                                         @RequestParam(required = false) ProjectStage stage) {
        byte[] content = projectService.exportProjects(projectService.searchManagedProjects(title, collegeId, stage));
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                .filename("projects-export.csv")
                .build().toString())
            .contentType(new MediaType("text", "csv"))
            .body(content);
    }
}
