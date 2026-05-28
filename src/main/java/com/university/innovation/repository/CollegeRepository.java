package com.university.innovation.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.university.innovation.domain.College;

public interface CollegeRepository extends JpaRepository<College, Long> {

    Optional<College> findByCode(String code);

    @Query("SELECT COUNT(u) FROM UserAccount u WHERE u.college.id = :collegeId")
    long countUsersByCollegeId(@Param("collegeId") Long collegeId);
}
