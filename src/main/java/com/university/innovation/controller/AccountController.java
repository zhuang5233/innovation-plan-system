package com.university.innovation.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.university.innovation.dto.PasswordChangeForm;
import com.university.innovation.service.UserAccountService;

import jakarta.validation.Valid;

@Controller
public class AccountController {

    private final UserAccountService userAccountService;

    public AccountController(UserAccountService userAccountService) {
        this.userAccountService = userAccountService;
    }

    @PreAuthorize("hasAnyRole('ADMIN','COLLEGE_ADMIN')")
    @GetMapping("/accounts/students")
    public String studentAccounts(@RequestParam(required = false) String name,
                                  @RequestParam(required = false) String studentNo,
                                  @RequestParam(required = false) Long collegeId,
                                  @RequestParam(required = false) String major,
                                  Model model) {
        model.addAttribute("students", userAccountService.searchStudents(name, studentNo, collegeId, major));
        model.addAttribute("colleges", userAccountService.findAllColleges());
        model.addAttribute("name", name);
        model.addAttribute("studentNo", studentNo);
        model.addAttribute("collegeId", collegeId);
        model.addAttribute("major", major);
        return "accounts/students";
    }

    @PreAuthorize("hasAnyRole('ADMIN','COLLEGE_ADMIN')")
    @GetMapping("/accounts/teachers")
    public String teacherAccounts(@RequestParam(required = false) String name,
                                  @RequestParam(required = false) String employeeNo,
                                  @RequestParam(required = false) Long collegeId,
                                  @RequestParam(required = false) String researchArea,
                                  Model model) {
        model.addAttribute("teachers", userAccountService.searchTeachers(name, employeeNo, collegeId, researchArea));
        model.addAttribute("colleges", userAccountService.findAllColleges());
        model.addAttribute("name", name);
        model.addAttribute("employeeNo", employeeNo);
        model.addAttribute("collegeId", collegeId);
        model.addAttribute("researchArea", researchArea);
        return "accounts/teachers";
    }

    @GetMapping("/accounts/password")
    public String passwordPage(Model model) {
        if (!model.containsAttribute("passwordChangeForm")) {
            model.addAttribute("passwordChangeForm", new PasswordChangeForm());
        }
        return "accounts/password";
    }

    @PostMapping("/accounts/password")
    public String changePassword(@Valid @ModelAttribute PasswordChangeForm passwordChangeForm,
                                 BindingResult bindingResult,
                                 RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.passwordChangeForm", bindingResult);
            redirectAttributes.addFlashAttribute("passwordChangeForm", passwordChangeForm);
            return "redirect:/accounts/password";
        }
        try {
            userAccountService.changeOwnPassword(passwordChangeForm);
            redirectAttributes.addFlashAttribute("successMessage", "密码修改成功");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            redirectAttributes.addFlashAttribute("passwordChangeForm", passwordChangeForm);
        }
        return "redirect:/accounts/password";
    }

    @PreAuthorize("hasAnyRole('ADMIN','COLLEGE_ADMIN')")
    @PostMapping("/accounts/{userId}/reset-password")
    public String resetPassword(@PathVariable Long userId,
                                @RequestParam String redirectTo,
                                RedirectAttributes redirectAttributes) {
        try {
            userAccountService.resetPassword(userId);
            redirectAttributes.addFlashAttribute("successMessage", "密码已重置为初始密码 Init@123456");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        String safeRedirect = (redirectTo != null && redirectTo.startsWith("/")) ? redirectTo : "/dashboard";
        return "redirect:" + safeRedirect;
    }
}
