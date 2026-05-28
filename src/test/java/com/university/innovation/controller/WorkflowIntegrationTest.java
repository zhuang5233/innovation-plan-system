package com.university.innovation.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;

import com.university.innovation.config.AppUserPrincipal;
import com.university.innovation.domain.ClosureStatus;
import com.university.innovation.domain.ProjectStage;
import com.university.innovation.repository.ClosureApplicationRepository;
import com.university.innovation.repository.CollegeRepository;
import com.university.innovation.repository.ProjectRepository;
import com.university.innovation.repository.UserAccountRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class WorkflowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ClosureApplicationRepository closureApplicationRepository;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private CollegeRepository collegeRepository;

    @Test
    void adminCanAccessProjectManagementPage() throws Exception {
        mockMvc.perform(get("/projects/manage")
                .with(user(loadUser("admin"))))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("项目管理与审核")));
    }

    @Test
    void collegeAdminOnlySeesOwnCollegeProjects() throws Exception {
        Long businessCollegeId = collegeRepository.findByCode("BA").orElseThrow().getId();
        mockMvc.perform(get("/projects/manage")
                .param("collegeId", String.valueOf(businessCollegeId))
                .with(user(loadUser("csadmin"))))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("基于视觉识别的实验室安全巡检平台")))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("校园文创数字化营销策略研究"))));
    }

    @Test
    void studentCannotAccessProjectManagementPage() throws Exception {
        mockMvc.perform(get("/projects/manage")
                .with(user(loadUser("s_zhangsan"))))
            .andExpect(status().isForbidden());
    }

    @Test
    void studentCanSubmitClosureForOwnProject() throws Exception {
        Long projectId = projectRepository.findAll().stream()
            .filter(project -> "DCX2026-001".equals(project.getCode()))
            .findFirst()
            .orElseThrow()
            .getId();

        mockMvc.perform(post("/closures/submit")
                .with(user(loadUser("s_zhangsan")))
                .with(csrf())
                .param("projectId", String.valueOf(projectId))
                .param("projectExecutionSummary", "完成核心模块联调与系统验证")
                .param("researchSummary", "形成平台原型、实验报告与演示材料"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/closures/new?projectId=" + projectId));

        var application = closureApplicationRepository.findByProjectId(projectId).orElseThrow();
        assertThat(application.getStatus()).isEqualTo(ClosureStatus.SUBMITTED);
        assertThat(application.getProject().getStage()).isEqualTo(ProjectStage.CLOSURE_SUBMITTED);
    }

    private AppUserPrincipal loadUser(String username) {
        return new AppUserPrincipal(userAccountRepository.findByUsername(username).orElseThrow());
    }
}
