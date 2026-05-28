package com.university.innovation.controller;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.university.innovation.domain.UserAccount;
import com.university.innovation.dto.CollegeAdminForm;
import com.university.innovation.dto.ProjectImportForm;
import com.university.innovation.dto.StudentImportForm;
import com.university.innovation.repository.CollegeRepository;
import com.university.innovation.repository.StudentProfileRepository;
import com.university.innovation.repository.ClosureApplicationRepository;
import com.university.innovation.repository.TeacherProfileRepository;
import com.university.innovation.service.AccountManagementService;
import com.university.innovation.service.ProjectImportService;

import jakarta.validation.Valid;

@Controller
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
public class AdminController {

    private final AccountManagementService accountManagementService;
    private final ProjectImportService projectImportService;
    private final CollegeRepository collegeRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final TeacherProfileRepository teacherProfileRepository;
    private final ClosureApplicationRepository closureApplicationRepository;

    public AdminController(AccountManagementService accountManagementService,
                          ProjectImportService projectImportService,
                          CollegeRepository collegeRepository,
                          StudentProfileRepository studentProfileRepository,
                          TeacherProfileRepository teacherProfileRepository,
                          ClosureApplicationRepository closureApplicationRepository) {
        this.accountManagementService = accountManagementService;
        this.projectImportService = projectImportService;
        this.collegeRepository = collegeRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.teacherProfileRepository = teacherProfileRepository;
        this.closureApplicationRepository = closureApplicationRepository;
    }

    @GetMapping("/admin/accounts")
    public String manageAccounts(Model model) {
        List<com.university.innovation.domain.College> colleges = collegeRepository.findAll();
        List<java.util.Map<String, Object>> collegesWithCount = colleges.stream().map(c -> {
            java.util.Map<String, Object> map = new java.util.HashMap<>();
            map.put("id", c.getId());
            map.put("code", c.getCode());
            map.put("name", c.getName());
            map.put("userCount", collegeRepository.countUsersByCollegeId(c.getId()));
            return map;
        }).toList();
        model.addAttribute("colleges", collegesWithCount);
        return "admin/accounts";
    }

    @PostMapping("/admin/colleges")
    public String addCollege(@RequestParam String code,
                           @RequestParam String name,
                           RedirectAttributes redirectAttributes) {
        try {
            com.university.innovation.domain.College college = new com.university.innovation.domain.College();
            college.setCode(code.trim());
            college.setName(name.trim());
            collegeRepository.save(college);
            redirectAttributes.addFlashAttribute("successMessage", "学院 " + name + " 添加成功");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", "添加失败：" + ex.getMessage());
        }
        return "redirect:/admin/accounts";
    }

    @PostMapping("/admin/colleges/{collegeId}/delete")
    public String deleteCollege(@PathVariable Long collegeId, RedirectAttributes redirectAttributes) {
        try {
            long userCount = collegeRepository.countUsersByCollegeId(collegeId);
            if (userCount > 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "该学院下有 " + userCount + " 个账号，无法删除");
            } else {
                collegeRepository.deleteById(collegeId);
                redirectAttributes.addFlashAttribute("successMessage", "学院删除成功");
            }
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", "删除失败：" + ex.getMessage());
        }
        return "redirect:/admin/accounts";
    }

    @PostMapping("/admin/accounts/students/{userId}/delete")
    @Transactional
    public String deleteStudentAccount(@PathVariable Long userId,
                                      @RequestParam(defaultValue = "/accounts/students") String redirectTo,
                                      RedirectAttributes redirectAttributes) {
        try {
            studentProfileRepository.findByUserId(userId).ifPresent(profile -> {
                closureApplicationRepository.findAll().stream()
                    .filter(c -> c.getApplicant().getId().equals(profile.getId()))
                    .forEach(closureApplicationRepository::delete);
                studentProfileRepository.delete(profile);
            });
            redirectAttributes.addFlashAttribute("successMessage", "学生账户已删除");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", "删除失败：" + ex.getMessage());
        }
        return "redirect:" + redirectTo;
    }

    @PostMapping("/admin/accounts/teachers/{userId}/delete")
    public String deleteTeacherAccount(@PathVariable Long userId,
                                      @RequestParam(defaultValue = "/accounts/teachers") String redirectTo,
                                      RedirectAttributes redirectAttributes) {
        try {
            teacherProfileRepository.findByUserId(userId)
                .ifPresent(teacherProfileRepository::delete);
            redirectAttributes.addFlashAttribute("successMessage", "教师账户已删除");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", "删除失败：" + ex.getMessage());
        }
        return "redirect:" + redirectTo;
    }

    @PostMapping("/admin/college-admin/create")
    public String createCollegeAdmin(@ModelAttribute @Valid CollegeAdminForm form,
                                   BindingResult bindingResult,
                                   RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
            return "redirect:/admin/accounts";
        }
        try {
            UserAccount created = accountManagementService.createCollegeAdmin(form);
            redirectAttributes.addFlashAttribute("successMessage",
                "院级管理员 " + created.getDisplayName() + " 创建成功，账号：" + created.getUsername());
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/accounts";
    }

    @PostMapping("/admin/students/import")
    public String importStudents(@RequestParam("file") MultipartFile file,
                                RedirectAttributes redirectAttributes) {
        if (file == null || file.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "请选择要导入的文件");
            return "redirect:/admin/accounts";
        }
        String filename = file.getOriginalFilename();
        try {
            AccountManagementService.ImportResult result;
            if (filename != null && filename.toLowerCase().endsWith(".csv")) {
                result = importStudentsFromCsv(file.getInputStream());
            } else {
                redirectAttributes.addFlashAttribute("errorMessage", "仅支持 CSV 格式文件");
                return "redirect:/admin/accounts";
            }
            redirectAttributes.addFlashAttribute("successMessage",
                "共处理 " + result.totalProcessed() + " 条，成功 " + result.successCount() + " 条，失败 " + result.errorCount() + " 条");
            if (!result.errors().isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage",
                    String.join("；", result.errors()));
            }
        } catch (IOException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", "文件读取失败：" + ex.getMessage());
        }
        return "redirect:/admin/accounts";
    }

    private AccountManagementService.ImportResult importStudentsFromCsv(java.io.InputStream inputStream) throws Exception {
        List<StudentImportForm> rows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            reader.readLine();
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] fields = splitCsvLine(line);
                if (fields.length < 4) continue;
                StudentImportForm form = new StudentImportForm();
                form.setDisplayName(fields[0].trim());
                form.setStudentNo(fields[1].trim());
                form.setCollegeId(Long.parseLong(fields[2].trim()));
                form.setMajor(fields[3].trim());
                if (fields.length > 4) form.setGrade(fields[4].trim());
                if (fields.length > 5) form.setInitialPassword(fields[5].trim());
                rows.add(form);
            }
        }
        return accountManagementService.importStudents(rows);
    }

    private ProjectImportService.ImportResult importProjectsFromCsv(java.io.InputStream inputStream) throws Exception {
        List<ProjectImportForm> rows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            reader.readLine();
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] fields = splitCsvLine(line);
                if (fields.length < 8) continue;
                ProjectImportForm form = new ProjectImportForm();
                form.setCode(fields[0].trim());
                form.setTitle(fields[1].trim());
                form.setCategory(fields[2].trim());
                form.setLevel(fields[3].trim());
                form.setDescription(fields[4].trim());
                form.setLeaderStudentNo(fields[5].trim());
                form.setAdvisorEmployeeNo(fields[6].trim());
                form.setCollegeId(Long.parseLong(fields[7].trim()));
                rows.add(form);
            }
        }
        return projectImportService.importProjects(rows);
    }

    private String[] splitCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                fields.add(current.toString());
                current = new StringBuilder();
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString());
        return fields.toArray(new String[0]);
    }
}
