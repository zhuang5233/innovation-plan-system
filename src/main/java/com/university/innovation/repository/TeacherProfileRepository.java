package com.university.innovation.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.university.innovation.domain.TeacherProfile;

public interface TeacherProfileRepository extends JpaRepository<TeacherProfile, Long> {

    Optional<TeacherProfile> findByUserId(Long userId);

    @Query("""
        select t from TeacherProfile t
        where (:collegeId is null or t.user.college.id = :collegeId)
          and (:name is null or lower(t.user.displayName) like lower(concat('%', :name, '%')))
          and (:employeeNo is null or lower(t.employeeNo) like lower(concat('%', :employeeNo, '%')))
          and (:researchArea is null or lower(t.researchArea) like lower(concat('%', :researchArea, '%')))
        order by t.user.displayName asc
        """)
    List<TeacherProfile> search(@Param("collegeId") Long collegeId,
                                @Param("name") String name,
                                @Param("employeeNo") String employeeNo,
                                @Param("researchArea") String researchArea);
}
