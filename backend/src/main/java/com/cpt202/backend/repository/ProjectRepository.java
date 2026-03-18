package com.cpt202.backend.repository;

import com.cpt202.backend.entity.Project;
import com.cpt202.backend.enums.ProjectStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectRepository extends JpaRepository<Project, String> {

    List<Project> findByTeacherTeacherId(Long teacherId);

    List<Project> findByStatus(ProjectStatus status);

    List<Project> findByTeacherTeacherIdAndStatus(Long teacherId, ProjectStatus status);
}
