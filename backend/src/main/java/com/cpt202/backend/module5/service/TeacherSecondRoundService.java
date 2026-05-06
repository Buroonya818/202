package com.cpt202.backend.module5.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.SystemPolicySettings;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.RecommendationPolicy;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationOfferRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.SystemPolicySettingsRepository;
import com.cpt202.backend.shared.service.ApplicationMembershipSupportService;
import com.cpt202.backend.shared.service.SecondRoundPolicyService;
import java.time.LocalDateTime;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TeacherSecondRoundService {

    private final AccountRepository accountRepository;
    private final ProjectRepository projectRepository;
    private final ApplicationRepository applicationRepository;
    private final ApplicationOfferRepository applicationOfferRepository;
    private final SystemPolicySettingsRepository systemPolicySettingsRepository;
    private final ApplicationMembershipSupportService applicationMembershipSupportService;
    private final SecondRoundPolicyService secondRoundPolicyService;

    public TeacherSecondRoundService(
        AccountRepository accountRepository,
        ProjectRepository projectRepository,
        ApplicationRepository applicationRepository,
        ApplicationOfferRepository applicationOfferRepository,
        SystemPolicySettingsRepository systemPolicySettingsRepository,
        ApplicationMembershipSupportService applicationMembershipSupportService,
        SecondRoundPolicyService secondRoundPolicyService
    ) {
        this.accountRepository = accountRepository;
        this.projectRepository = projectRepository;
        this.applicationRepository = applicationRepository;
        this.applicationOfferRepository = applicationOfferRepository;
        this.systemPolicySettingsRepository = systemPolicySettingsRepository;
        this.applicationMembershipSupportService = applicationMembershipSupportService;
        this.secondRoundPolicyService = secondRoundPolicyService;
    }

    @Transactional
    public Result<Void> requestSecondRound(Long accountId, String projectCode) {
        Teacher teacher = getTeacherByAccount(accountId);
        Project project = projectRepository.findById(projectCode).orElseThrow(() -> new IllegalArgumentException("Project not found"));
        if (!Objects.equals(project.getTeacher().getTeacherId(), teacher.getTeacherId())) {
            return Result.failure(403, "You can only request second round for your own project");
        }
        if (!Boolean.TRUE.equals(getSettings().getSecondRoundEnabled())) {
            return Result.failure(400, "Admin must initialize second-round collection before this project can open");
        }
        if (secondRoundPolicyService.vacancyCount(project) <= 0) {
            return Result.failure(400, "Only projects with vacancies can open second-round collection");
        }
        if (Boolean.TRUE.equals(project.getSecondRoundRequested())) {
            return Result.success("Second-round collection is already open for this project", null);
        }
        project.setSecondRoundRequested(true);
        project.setSecondRoundRequestedAt(LocalDateTime.now());
        projectRepository.save(project);
        return Result.success("Second-round collection opened for this project", null);
    }

    public void acceptSecondRoundApplication(Application application) {
        application.setStatus(ApplicationStatus.ACCEPTED);
        applicationRepository.save(application);
        applicationOfferRepository.findById(application.getApplicationId())
            .ifPresent(applicationOfferRepository::delete);
        applicationMembershipSupportService.acceptApplicationIntoMembership(application);
    }

    private Teacher getTeacherByAccount(Long accountId) {
        Account account = accountRepository.findById(accountId).orElseThrow(() -> new IllegalArgumentException("Account not found"));
        if (account.getIdentity() != AccountIdentity.TEACHER || account.getTeacher() == null) {
            throw new IllegalArgumentException("Teacher account required");
        }
        return account.getTeacher();
    }

    private SystemPolicySettings getSettings() {
        return systemPolicySettingsRepository.findAll().stream()
            .findFirst()
            .orElseGet(() -> systemPolicySettingsRepository.save(SystemPolicySettings.builder().recommendationPolicy(RecommendationPolicy.DEFAULT).build()));
    }
}
