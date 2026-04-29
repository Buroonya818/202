package com.cpt202.backend.repository;

import com.cpt202.backend.entity.ProjectArtifact;
import com.cpt202.backend.enums.ProjectArtifactType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectArtifactRepository extends JpaRepository<ProjectArtifact, Long> {

    List<ProjectArtifact> findByProjectProjectCodeOrderByCreatedAtDesc(String projectCode);

    List<ProjectArtifact> findByProjectProjectCodeAndArtifactTypeOrderByCreatedAtDesc(String projectCode, ProjectArtifactType artifactType);
}
