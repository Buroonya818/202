package com.cpt202.backend.repository;

import com.cpt202.backend.entity.ApplicationQuestionAnswer;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationQuestionAnswerRepository extends JpaRepository<ApplicationQuestionAnswer, Long> {

    List<ApplicationQuestionAnswer> findByApplicationApplicationIdOrderByQuestionSortOrderAsc(Long applicationId);

    List<ApplicationQuestionAnswer> findByApplicationApplicationIdIn(Collection<Long> applicationIds);

    List<ApplicationQuestionAnswer> findByApplicationApplicationIdInOrderByApplicationApplicationIdAscQuestionSortOrderAsc(Collection<Long> applicationIds);
}
