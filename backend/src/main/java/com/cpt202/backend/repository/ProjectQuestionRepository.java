package com.cpt202.backend.repository;

import com.cpt202.backend.entity.ProjectQuestion;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectQuestionRepository extends JpaRepository<ProjectQuestion, Long> {

    List<ProjectQuestion> findByProjectCodeOrderByCreatedAtDesc(String projectCode);
}
