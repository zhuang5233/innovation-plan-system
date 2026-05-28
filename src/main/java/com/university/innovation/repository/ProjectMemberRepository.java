package com.university.innovation.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.university.innovation.domain.ProjectMember;

public interface ProjectMemberRepository extends JpaRepository<ProjectMember, Long> {

    boolean existsByProjectIdAndStudentId(Long projectId, Long studentId);
}
