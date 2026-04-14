package com.cpt202.backend.repository;

import com.cpt202.backend.entity.FavoriteProject;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FavoriteProjectRepository extends JpaRepository<FavoriteProject, Long> {

    boolean existsByAccountAccountIdAndProjectProjectCode(Long accountId, String projectCode);

    List<FavoriteProject> findByAccountAccountId(Long accountId);

    @Query("select fp.project.projectCode from FavoriteProject fp where fp.account.accountId = :accountId")
    List<String> findProjectCodesByAccountId(@Param("accountId") Long accountId);

    void deleteByAccountAccountIdAndProjectProjectCode(Long accountId, String projectCode);
}
