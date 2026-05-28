package com.university.innovation.domain;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "closure_applications")
public class ClosureApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false, unique = true)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "applicant_id", nullable = false)
    private StudentProfile applicant;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ClosureStatus status;

    @Column(nullable = false, length = 4000)
    private String conclusionSummary;

    @Column(nullable = false, length = 4000)
    private String achievements;

    @Column(length = 4000)
    private String budgetUsage;

    @Column(length = 1000)
    private String auditComment;

    private LocalDateTime submittedAt;

    @Column(nullable = false)
    private LocalDateTime lastSavedAt;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ClosureAttachment> attachments = new ArrayList<>();

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
        lastSavedAt = createdAt;
    }

    @PreUpdate
    public void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Project getProject() {
        return project;
    }

    public void setProject(Project project) {
        this.project = project;
    }

    public StudentProfile getApplicant() {
        return applicant;
    }

    public void setApplicant(StudentProfile applicant) {
        this.applicant = applicant;
    }

    public ClosureStatus getStatus() {
        return status;
    }

    public void setStatus(ClosureStatus status) {
        this.status = status;
    }

    public String getConclusionSummary() {
        return conclusionSummary;
    }

    public void setConclusionSummary(String conclusionSummary) {
        this.conclusionSummary = conclusionSummary;
    }

    public String getAchievements() {
        return achievements;
    }

    public void setAchievements(String achievements) {
        this.achievements = achievements;
    }

    public String getBudgetUsage() {
        return budgetUsage;
    }

    public void setBudgetUsage(String budgetUsage) {
        this.budgetUsage = budgetUsage;
    }

    public String getAuditComment() {
        return auditComment;
    }

    public void setAuditComment(String auditComment) {
        this.auditComment = auditComment;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(LocalDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }

    public LocalDateTime getLastSavedAt() {
        return lastSavedAt;
    }

    public void setLastSavedAt(LocalDateTime lastSavedAt) {
        this.lastSavedAt = lastSavedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public List<ClosureAttachment> getAttachments() {
        return attachments;
    }
}
