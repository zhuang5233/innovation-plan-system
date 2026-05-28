package com.university.innovation.controller;

import java.util.List;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.university.innovation.domain.Project;
import com.university.innovation.domain.Role;
import com.university.innovation.domain.UserAccount;
import com.university.innovation.service.CurrentUserService;
import com.university.innovation.service.ProjectService;
import com.university.innovation.service.UserAccountService;

@Controller
public class AuthController {

    private final CurrentUserService currentUserService;
    private final ProjectService projectService;
    private final UserAccountService userAccountService;

    public AuthController(CurrentUserService currentUserService,
                          ProjectService projectService,
                          UserAccountService userAccountService) {
        this.currentUserService = currentUserService;
        this.projectService = projectService;
        this.userAccountService = userAccountService;
    }

    @GetMapping("/login")
    public String login(Authentication authentication) {
        if (authentication != null && authentication.isAuthenticated()
            && !(authentication instanceof AnonymousAuthenticationToken)) {
            return "redirect:/dashboard";
        }
        return "login";
    }

    @GetMapping({"/", "/dashboard"})
    public String dashboard(Model model) {
        UserAccount currentUser = currentUserService.getCurrentUser();
        model.addAttribute("role", currentUser.getRole());
        model.addAttribute("forcePasswordChange", currentUser.isForcePasswordChange());
        if (currentUser.getRole() == Role.ADMIN || currentUser.getRole() == Role.COLLEGE_ADMIN) {
            List<Project> projects = projectService.searchManagedProjects(null, null, null);
            model.addAttribute("projectCount", projects.size());
            model.addAttribute("pendingClosureCount", projectService.countPendingClosures(projects));
            model.addAttribute("collegeCount", userAccountService.findAllColleges().size());
        } else {
            List<Project> projects = projectService.getEligibleProjectsForStudent();
            model.addAttribute("projectCount", projects.size());
            model.addAttribute("pendingClosureCount", projects.stream().filter(p -> p.getClosureApplication() != null).count());
            model.addAttribute("collegeCount", currentUser.getCollege() == null ? 0 : 1);
        }
        return "dashboard";
    }
}
