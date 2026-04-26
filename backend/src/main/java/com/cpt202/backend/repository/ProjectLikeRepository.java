package com.cpt202.backend.repository;

import com.cpt202.backend.entity.ProjectLike;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProjectLikeRepository extends JpaRepository<ProjectLike, Long> {

    boolean existsByAccountAccountIdAndProjectProjectCode(Long accountId, String projectCode);

    @Query("select pl.project.projectCode from ProjectLike pl where pl.account.accountId = :accountId")
    List<String> findProjectCodesByAccountId(@Param("accountId") Long accountId);

    long countByProjectProjectCode(String projectCode);

    void deleteByAccountAccountIdAndProjectProjectCode(Long accountId, String projectCode);
}
