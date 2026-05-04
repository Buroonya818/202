package com.cpt202.backend.repository;

import com.cpt202.backend.entity.ProjectApplicationQuestion;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectApplicationQuestionRepository extends JpaRepository<ProjectApplicationQuestion, Long> {

    List<ProjectApplicationQuestion> findByProjectProjectCodeOrderBySortOrderAsc(String projectCode);

    List<ProjectApplicationQuestion> findByProjectProjectCodeInOrderByProjectProjectCodeAscSortOrderAsc(Collection<String> projectCodes);

    void deleteByProjectProjectCode(String projectCode);
}
