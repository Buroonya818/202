package com.cpt202.backend.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.admin.AdminDashboardResponse;
import com.cpt202.backend.dto.admin.QaModerationRequest;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectMember;
import com.cpt202.backend.entity.QaPost;
import com.cpt202.backend.entity.SystemPolicySettings;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.enums.QaPostStatus;
import com.cpt202.backend.enums.RecommendationPolicy;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.ProjectMemberRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.QaPostRepository;
import com.cpt202.backend.repository.SystemPolicySettingsRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminPolicyService {

    private final AccountRepository accountRepository;
    private final ProjectRepository projectRepository;
    private final ApplicationRepository applicationRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final SystemPolicySettingsRepository systemPolicySettingsRepository;
    private final QaPostRepository qaPostRepository;

    public AdminPolicyService(
        AccountRepository accountRepository,
        ProjectRepository projectRepository,
        ApplicationRepository applicationRepository,
        ProjectMemberRepository projectMemberRepository,
        SystemPolicySettingsRepository systemPolicySettingsRepository,
        QaPostRepository qaPostRepository
    ) {
        this.accountRepository = accountRepository;
        this.projectRepository = projectRepository;
        this.applicationRepository = applicationRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.systemPolicySettingsRepository = systemPolicySettingsRepository;
        this.qaPostRepository = qaPostRepository;
    }

    @Transactional(readOnly = true)
    public Result<AdminDashboardResponse> getDashboard() {
        List<Account> accounts = accountRepository.findAll();
        List<Project> vacancyProjects = projectRepository.findAll().stream()
            .filter(project -> project.getStatus() == ProjectStatus.AVAILABLE)
            .filter(project -> (project.getCapacity() == null ? 0 : project.getCapacity()) > (project.getCurrentMembers() == null ? 0 : project.getCurrentMembers()))
            .toList();
        List<QaPost> flaggedPosts = qaPostRepository.findByStatusOrderByUpdatedAtDesc(QaPostStatus.MASKED);
        SystemPolicySettings settings = getSettings();

        long unmatchedStudents = accounts.stream()
            .filter(account -> account.getIdentity() == AccountIdentity.STUDENT && Boolean.TRUE.equals(account.getIsActive()))
            .filter(account -> account.getStudent() != null)
            .filter(account -> projectMemberRepository.findByStudentStudentId(account.getStudent().getStudentId()).isEmpty())
            .count();

        AdminDashboardResponse response = AdminDashboardResponse.builder()
            .summary(
                AdminDashboardResponse.Summary.builder()
                    .activeAccounts((int) accounts.stream().filter(account -> Boolean.TRUE.equals(account.getIsActive())).count())
                    .studentAccounts((int) accounts.stream().filter(account -> account.getIdentity() == AccountIdentity.STUDENT && Boolean.TRUE.equals(account.getIsActive())).count())
                    .teacherAccounts((int) accounts.stream().filter(account -> account.getIdentity() == AccountIdentity.TEACHER && Boolean.TRUE.equals(account.getIsActive())).count())
                    .unmatchedStudents((int) unmatchedStudents)
                    .vacancyProjects(vacancyProjects.size())
                    .flaggedPosts(flaggedPosts.size())
                    .build()
            )
            .policy(
                AdminDashboardResponse.PolicySnapshot.builder()
                    .blindRecruiting(Boolean.TRUE.equals(settings.getBlindRecruiting()))
                    .secondRoundEnabled(Boolean.TRUE.equals(settings.getSecondRoundEnabled()))
                    .recommendationPolicy(settings.getRecommendationPolicy())
                    .secondRoundInitializedAt(settings.getSecondRoundInitializedAt())
                    .build()
            )
            .accounts(accounts.stream().map(this::toAccountCard).toList())
            .vacancyProjects(vacancyProjects.stream().map(this::toVacancyCard).toList())
            .flaggedPosts(flaggedPosts.stream().map(this::toFlaggedCard).toList())
            .build();
        return Result.success("Admin dashboard fetched", response);
    }

    @Transactional
    public Result<Void> deleteAccount(Long accountId) {
        Account account = accountRepository.findById(accountId).orElseThrow(() -> new IllegalArgumentException("Account not found"));
        if (account.getIdentity() == AccountIdentity.ADMIN) {
            return Result.failure(400, "Admin accounts cannot be deleted");
        }

        if (account.getIdentity() == AccountIdentity.TEACHER && account.getTeacher() != null) {
            List<Project> projects = projectRepository.findByTeacherTeacherId(account.getTeacher().getTeacherId());
            for (Project project : projects) {
                project.setStatus(ProjectStatus.ARCHIVED);
            }
            projectRepository.saveAll(projects);

            List<Application> applications = applicationRepository.findByTeacherTeacherId(account.getTeacher().getTeacherId());
            for (Application application : applications) {
                if (application.getStatus() != ApplicationStatus.ACCEPTED) {
                    application.setStatus(ApplicationStatus.REJECTED);
                    application.setOfferExpireAt(null);
                }
            }
            applicationRepository.saveAll(applications);
        }

        if (account.getIdentity() == AccountIdentity.STUDENT && account.getStudent() != null) {
            List<Application> applications = applicationRepository.findByStudentStudentId(account.getStudent().getStudentId());
            for (Application application : applications) {
                application.setStatus(ApplicationStatus.WITHDRAWN);
                application.setWithdrawnAt(LocalDateTime.now());
                application.setOfferExpireAt(null);
            }
            applicationRepository.saveAll(applications);

            List<ProjectMember> members = projectMemberRepository.findByStudentStudentId(account.getStudent().getStudentId());
            projectMemberRepository.deleteAll(members);
            members.stream().map(member -> member.getProject().getProjectCode()).distinct().forEach(this::syncProjectMemberCount);
        }

        String stamp = "-deleted-" + System.currentTimeMillis();
        account.setIsActive(false);
        account.setUsername(account.getUsername() + stamp);
        account.setEmail(account.getEmail() == null ? null : account.getEmail() + stamp);
        account.setPhone(account.getPhone() == null ? null : account.getPhone() + stamp);
        accountRepository.save(account);
        return Result.success("Account deleted with cascading cleanup", null);
    }

    @Transactional
    public Result<Void> initializeSecondRound() {
        boolean hasPendingRequest = projectRepository.findAll().stream()
            .anyMatch(project -> Boolean.TRUE.equals(project.getSecondRoundRequested()) && vacancyCount(project) > 0);
        if (!hasPendingRequest) {
            return Result.failure(400, "No vacancy project has requested second-round collection yet");
        }
        SystemPolicySettings settings = getSettings();
        settings.setSecondRoundEnabled(true);
        settings.setSecondRoundInitializedAt(LocalDateTime.now());
        systemPolicySettingsRepository.save(settings);
        return Result.success("Second round initialized and notifications dispatched", null);
    }

    @Transactional
    public Result<Void> setBlindRecruiting(boolean enabled) {
        SystemPolicySettings settings = getSettings();
        settings.setBlindRecruiting(enabled);
        systemPolicySettingsRepository.save(settings);
        return Result.success("Blind recruiting policy updated", null);
    }

    @Transactional
    public Result<Void> setRecommendationPolicy(RecommendationPolicy policy) {
        SystemPolicySettings settings = getSettings();
        settings.setRecommendationPolicy(policy == null ? RecommendationPolicy.DEFAULT : policy);
        systemPolicySettingsRepository.save(settings);
        return Result.success("Recommendation policy updated", null);
    }

    @Transactional
    public Result<Void> moderateQaPost(Long postId, QaModerationRequest request) {
        QaPost post = qaPostRepository.findById(postId).orElseThrow(() -> new IllegalArgumentException("Post not found"));
        String action = request.getAction().trim().toUpperCase();
        if ("IGNORE".equals(action)) {
            post.setMasked(false);
            post.setStatus(QaPostStatus.ACTIVE);
        } else if ("MODIFY".equals(action)) {
            if (request.getContent() == null || request.getContent().isBlank()) {
                return Result.failure(400, "Modified content cannot be blank");
            }
            post.setContent(request.getContent().trim());
            post.setMasked(false);
            post.setStatus(QaPostStatus.ACTIVE);
        } else if ("WITHDRAW".equals(action)) {
            post.setStatus(QaPostStatus.WITHDRAWN);
            post.setMasked(false);
        } else {
            return Result.failure(400, "Unsupported moderation action");
        }
        post.setAdminNote(request.getAdminNote());
        qaPostRepository.save(post);
        return Result.success("Flagged Q&A content handled", null);
    }

    public SystemPolicySettings getSettings() {
        return systemPolicySettingsRepository.findById(1L).orElseGet(() -> systemPolicySettingsRepository.save(
            SystemPolicySettings.builder().settingsId(1L).recommendationPolicy(RecommendationPolicy.DEFAULT).build()
        ));
    }

    private AdminDashboardResponse.AccountCard toAccountCard(Account account) {
        String displayName = account.getUsername();
        String department = "";
        int projectCount = 0;
        int applicationCount = 0;

        if (account.getStudent() != null) {
            displayName = account.getStudent().getName();
            department = account.getStudent().getDepartment();
            applicationCount = applicationRepository.findByStudentStudentId(account.getStudent().getStudentId()).size();
        } else if (account.getTeacher() != null) {
            displayName = account.getTeacher().getName();
            department = account.getTeacher().getDepartment();
            projectCount = projectRepository.findByTeacherTeacherId(account.getTeacher().getTeacherId()).size();
        }

        return AdminDashboardResponse.AccountCard.builder()
            .accountId(account.getAccountId())
            .username(account.getUsername())
            .displayName(displayName)
            .department(department)
            .identity(account.getIdentity())
            .active(Boolean.TRUE.equals(account.getIsActive()))
            .projectCount(projectCount)
            .applicationCount(applicationCount)
            .build();
    }

    private AdminDashboardResponse.VacancyProjectCard toVacancyCard(Project project) {
        int currentMembers = project.getCurrentMembers() == null ? 0 : project.getCurrentMembers();
        int capacity = project.getCapacity() == null ? 0 : project.getCapacity();
        return AdminDashboardResponse.VacancyProjectCard.builder()
            .projectCode(project.getProjectCode())
            .title(project.getTitle())
            .teacherName(project.getTeacher() == null ? "" : project.getTeacher().getName())
            .capacity(capacity)
            .currentMembers(currentMembers)
            .vacancies(Math.max(0, capacity - currentMembers))
            .secondRoundRequested(Boolean.TRUE.equals(project.getSecondRoundRequested()))
            .secondRoundRequestedAt(project.getSecondRoundRequestedAt())
            .delegatedReviewerName(resolveAccountDisplayName(project.getDelegatedReviewerAccountId()))
            .build();
    }

    private AdminDashboardResponse.FlaggedPostCard toFlaggedCard(QaPost post) {
        return AdminDashboardResponse.FlaggedPostCard.builder()
            .postId(post.getPostId())
            .title(post.getTitle())
            .content(post.getContent())
            .authorDisplayName(post.getAuthorDisplayName())
            .status(post.getStatus())
            .reportCount(post.getReportCount())
            .masked(Boolean.TRUE.equals(post.getMasked()))
            .updatedAt(post.getUpdatedAt())
            .build();
    }

    private void syncProjectMemberCount(String projectCode) {
        projectRepository.findById(projectCode).ifPresent(project -> {
            project.setCurrentMembers(projectMemberRepository.findByProjectProjectCode(projectCode).size());
            projectRepository.save(project);
        });
    }

    private int vacancyCount(Project project) {
        return Math.max(0, (project.getCapacity() == null ? 0 : project.getCapacity()) - (project.getCurrentMembers() == null ? 0 : project.getCurrentMembers()));
    }

    private String resolveAccountDisplayName(Long accountId) {
        if (accountId == null) {
            return null;
        }
        return accountRepository.findById(accountId)
            .map(account -> {
                if (account.getStudent() != null) return account.getStudent().getName();
                if (account.getTeacher() != null) return account.getTeacher().getName();
                return account.getUsername();
            })
            .orElse(null);
    }
}
