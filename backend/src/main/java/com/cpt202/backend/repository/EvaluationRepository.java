package com.cpt202.backend.repository;

import com.cpt202.backend.entity.Evaluation;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EvaluationRepository extends JpaRepository<Evaluation, Long> {

    Optional<Evaluation> findByProjectMemberMemberId(Long memberId);

    List<Evaluation> findByProjectMemberProjectProjectCode(String projectCode);
}
