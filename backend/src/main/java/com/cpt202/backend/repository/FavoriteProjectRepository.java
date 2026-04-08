package com.cpt202.backend.repository;

import com.cpt202.backend.entity.FavoriteProject;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FavoriteProjectRepository extends JpaRepository<FavoriteProject, Long> {

    boolean existsByAccountAccountIdAndProjectProjectCode(Long accountId, String projectCode);

    List<FavoriteProject> findByAccountAccountId(Long accountId);

    void deleteByAccountAccountIdAndProjectProjectCode(Long accountId, String projectCode);
}
