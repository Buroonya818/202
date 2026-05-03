package com.cpt202.backend.repository;

import com.cpt202.backend.entity.ProjectQuestion;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProjectQuestionRepository extends JpaRepository<ProjectQuestion, Long> {

    List<ProjectQuestion> findByProjectCodeOrderByCreatedAtDesc(String projectCode);

    @Query("""
        select question
        from ProjectQuestion question
        where question.projectCode = :projectCode
          and (question.hidden = false or question.hidden is null)
        order by question.createdAt desc
        """)
    List<ProjectQuestion> findVisibleByProjectCodeOrderByCreatedAtDesc(@Param("projectCode") String projectCode);
}
