package com.university.innovation.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.university.innovation.domain.StudentProfile;

public interface StudentProfileRepository extends JpaRepository<StudentProfile, Long> {

    Optional<StudentProfile> findByUserId(Long userId);

    @Query("""
        select s from StudentProfile s
        where (:collegeId is null or s.user.college.id = :collegeId)
          and (:name is null or lower(s.user.displayName) like lower(concat('%', :name, '%')))
          and (:studentNo is null or lower(s.studentNo) like lower(concat('%', :studentNo, '%')))
          and (:major is null or lower(s.major) like lower(concat('%', :major, '%')))
        order by s.user.displayName asc
        """)
    List<StudentProfile> search(@Param("collegeId") Long collegeId,
                                @Param("name") String name,
                                @Param("studentNo") String studentNo,
                                @Param("major") String major);
}
