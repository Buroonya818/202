package com.cpt202.backend.repository;

import com.cpt202.backend.entity.ProjectShowcaseProfile;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectShowcaseProfileRepository extends JpaRepository<ProjectShowcaseProfile, String> {

    List<ProjectShowcaseProfile> findByProjectProjectCodeIn(Collection<String> projectCodes);
}
