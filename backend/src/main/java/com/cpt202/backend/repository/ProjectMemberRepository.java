package com.cpt202.backend.repository;

import com.cpt202.backend.entity.ProjectMember;
import com.cpt202.backend.enums.ProjectMemberStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectMemberRepository extends JpaRepository<ProjectMember, Long> {

    boolean existsByStudentStudentIdAndProjectProjectCode(Long studentId, String projectCode);

    List<ProjectMember> findByStudentStudentId(Long studentId);

    List<ProjectMember> findByProjectProjectCode(String projectCode);

    List<ProjectMember> findByStatus(ProjectMemberStatus status);
}
