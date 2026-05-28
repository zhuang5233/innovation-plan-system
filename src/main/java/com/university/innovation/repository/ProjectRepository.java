package com.university.innovation.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.university.innovation.domain.Project;
import com.university.innovation.domain.ProjectStage;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    @Query("""
        select distinct p from Project p
        left join fetch p.closureApplication ca
        where (:collegeId is null or p.college.id = :collegeId)
          and (:title is null or lower(p.title) like lower(concat('%', :title, '%')))
          and (:stage is null or p.stage = :stage)
        order by p.updatedAt desc
        """)
    List<Project> searchManagedProjects(@Param("collegeId") Long collegeId,
                                        @Param("title") String title,
                                        @Param("stage") ProjectStage stage);

    @Query("""
        select distinct p from Project p
        left join fetch p.closureApplication ca
        left join p.members m
        where p.stage in :stages
          and (p.leader.id = :studentId or m.student.id = :studentId)
        order by p.updatedAt desc
        """)
    List<Project> findEligibleProjects(@Param("studentId") Long studentId,
                                       @Param("stages") Collection<ProjectStage> stages);
}
