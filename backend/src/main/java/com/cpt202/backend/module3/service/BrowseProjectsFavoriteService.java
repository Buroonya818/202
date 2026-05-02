package com.cpt202.backend.module3.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.FavoriteProject;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.FavoriteProjectRepository;
import com.cpt202.backend.repository.ProjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BrowseProjectsFavoriteService {

    private final AccountRepository accountRepository;
    private final ProjectRepository projectRepository;
    private final FavoriteProjectRepository favoriteProjectRepository;

    public BrowseProjectsFavoriteService(
        AccountRepository accountRepository,
        ProjectRepository projectRepository,
        FavoriteProjectRepository favoriteProjectRepository
    ) {
        this.accountRepository = accountRepository;
        this.projectRepository = projectRepository;
        this.favoriteProjectRepository = favoriteProjectRepository;
    }

    @Transactional
    public Result<Void> applyAllFavorites(Long accountId) {
        getStudentAccount(accountId);
        return Result.failure(410, "Favorite batch apply has been removed. Apply to projects one by one from the hall or favorites list.");
    }

    @Transactional
    public Result<Void> addFavorite(Long accountId, String projectCode) {
        Account account = getStudentAccount(accountId);
        Project project = projectRepository.findById(projectCode)
            .orElseThrow(() -> new IllegalArgumentException("Project not found"));
        if (!favoriteProjectRepository.existsByAccountAccountIdAndProjectProjectCode(account.getAccountId(), projectCode)) {
            favoriteProjectRepository.save(FavoriteProject.builder().account(account).project(project).build());
        }
        return Result.success("Project added to favorites", null);
    }

    @Transactional
    public Result<Void> removeFavorite(Long accountId, String projectCode) {
        getStudentAccount(accountId);
        favoriteProjectRepository.deleteByAccountAccountIdAndProjectProjectCode(accountId, projectCode);
        return Result.success("Project removed from favorites", null);
    }

    private Account getStudentAccount(Long accountId) {
        Account account = accountRepository.findById(accountId)
            .orElseThrow(() -> new IllegalArgumentException("Account not found"));
        if (account.getIdentity() != AccountIdentity.STUDENT || account.getStudent() == null) {
            throw new IllegalArgumentException("Student account required");
        }
        return account;
    }
}
