package com.university.innovation.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.university.innovation.domain.ClosureApplication;

public interface ClosureApplicationRepository extends JpaRepository<ClosureApplication, Long> {

    Optional<ClosureApplication> findByProjectId(Long projectId);
}
