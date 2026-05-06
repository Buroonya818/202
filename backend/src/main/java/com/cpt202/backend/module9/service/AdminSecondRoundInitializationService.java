package com.cpt202.backend.module9.service;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.ApplicationWithdrawal;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectMember;
import com.cpt202.backend.entity.SystemPolicySettings;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ApplicationRound;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ApplicationWithdrawalReason;
import com.cpt202.backend.enums.ProjectMemberStatus;
import com.cpt202.backend.enums.RecommendationPolicy;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationInterviewRepository;
import com.cpt202.backend.repository.ApplicationOfferRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.ApplicationWithdrawalRepository;
import com.cpt202.backend.repository.ProjectMemberRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.SystemPolicySettingsRepository;
import com.cpt202.backend.shared.service.SecondRoundPolicyService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminSecondRoundInitializationService {

    public record SecondRoundInitialization(
        List<Project> targetProjects,
        List<Account> unmatchedStudents,
        List<Account> targetTeachers,
        int closedOrdinaryApplicationCount,
        int expiredTerminationRequestCount
    ) {}

    private final AccountRepository accountRepository;
    private final ProjectRepository projectRepository;
    private final ApplicationRepository applicationRepository;
    private final ApplicationInterviewRepository applicationInterviewRepository;
    private final ApplicationOfferRepository applicationOfferRepository;
    private final ApplicationWithdrawalRepository applicationWithdrawalRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final SystemPolicySettingsRepository systemPolicySettingsRepository;
    private final SecondRoundPolicyService secondRoundPolicyService;

    public AdminSecondRoundInitializationService(
        AccountRepository accountRepository,
        ProjectRepository projectRepository,
        ApplicationRepository applicationRepository,
        ApplicationInterviewRepository applicationInterviewRepository,
        ApplicationOfferRepository applicationOfferRepository,
        ApplicationWithdrawalRepository applicationWithdrawalRepository,
        ProjectMemberRepository projectMemberRepository,
        SystemPolicySettingsRepository systemPolicySettingsRepository,
        SecondRoundPolicyService secondRoundPolicyService
    ) {
        this.accountRepository = accountRepository;
        this.projectRepository = projectRepository;
        this.applicationRepository = applicationRepository;
        this.applicationInterviewRepository = applicationInterviewRepository;
        this.applicationOfferRepository = applicationOfferRepository;
        this.applicationWithdrawalRepository = applicationWithdrawalRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.systemPolicySettingsRepository = systemPolicySettingsRepository;
        this.secondRoundPolicyService = secondRoundPolicyService;
    }

    @Transactional
    public SecondRoundInitialization initializeSecondRound() {
        LocalDateTime now = LocalDateTime.now();
        List<Project> targetProjects = projectRepository.findAll().stream()
            .filter(project -> Boolean.TRUE.equals(project.getSecondRoundRequested()) && secondRoundPolicyService.vacancyCount(project) > 0)
            .toList();

        List<ProjectMember> expiredTerminationRequests = projectMemberRepository.findByStatus(ProjectMemberStatus.PENDING_TERMINATION);
        for (ProjectMember member : expiredTerminationRequests) {
            member.setStatus(ProjectMemberStatus.ACTIVE);
            member.setTerminationReason(null);
            member.setTeacherFeedback("Exit request expired because second-round collection has opened.");
        }
        projectMemberRepository.saveAll(expiredTerminationRequests);

        List<Application> closedOrdinaryApplications = applicationRepository.findAll().stream()
            .filter(application -> application.getApplicationRound() != ApplicationRound.SECOND_ROUND)
            .filter(application -> Set.of(ApplicationStatus.PENDING, ApplicationStatus.PROVISIONAL_ACCEPTED).contains(application.getStatus()))
            .toList();
        for (Application application : closedOrdinaryApplications) {
            application.setStatus(ApplicationStatus.WITHDRAWN);
            recordWithdrawal(application, ApplicationWithdrawalReason.WITHDRAWN_BY_SECOND_ROUND_OPEN, now);
            applicationInterviewRepository.findById(application.getApplicationId())
                .ifPresent(applicationInterviewRepository::delete);
        }
        applicationRepository.saveAll(closedOrdinaryApplications);
        applicationOfferRepository.deleteAll(applicationOfferRepository.findAllById(closedOrdinaryApplications.stream()
            .map(Application::getApplicationId)
            .toList()));

        List<Account> unmatchedStudents = accountRepository.findAll().stream()
            .filter(account -> account.getIdentity() == AccountIdentity.STUDENT && Boolean.TRUE.equals(account.getIsActive()))
            .filter(account -> account.getStudent() != null)
            .filter(account -> projectMemberRepository.findByStudentStudentId(account.getStudent().getStudentId()).isEmpty())
            .toList();

        List<Account> targetTeachers = accountRepository.findAll().stream()
            .filter(account -> account.getIdentity() == AccountIdentity.TEACHER && Boolean.TRUE.equals(account.getIsActive()))
            .filter(account -> account.getTeacher() != null)
            .filter(account -> targetProjects.stream().anyMatch(project -> project.getTeacher() != null
                && project.getTeacher().getTeacherId().equals(account.getTeacher().getTeacherId())))
            .toList();

        SystemPolicySettings settings = getSettings();
        settings.setSecondRoundEnabled(true);
        settings.setSecondRoundInitializedAt(now);
        systemPolicySettingsRepository.save(settings);

        return new SecondRoundInitialization(
            targetProjects,
            unmatchedStudents,
            targetTeachers,
            closedOrdinaryApplications.size(),
            expiredTerminationRequests.size()
        );
    }

    private SystemPolicySettings getSettings() {
        return systemPolicySettingsRepository.findAll().stream()
            .findFirst()
            .orElseGet(() -> systemPolicySettingsRepository.save(SystemPolicySettings.builder().recommendationPolicy(RecommendationPolicy.DEFAULT).build()));
    }

    private void recordWithdrawal(
        Application application,
        ApplicationWithdrawalReason reason,
        LocalDateTime withdrawnAt
    ) {
        ApplicationWithdrawal withdrawal = applicationWithdrawalRepository.findById(application.getApplicationId())
            .orElseGet(() -> ApplicationWithdrawal.builder().application(application).build());
        withdrawal.setWithdrawnAt(withdrawnAt);
        withdrawal.setWithdrawnReason(reason);
        applicationWithdrawalRepository.save(withdrawal);
    }
}
