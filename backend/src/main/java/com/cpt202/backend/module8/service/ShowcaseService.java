package com.cpt202.backend.module8.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.ShowcaseDashboardResponse;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectClosure;
import com.cpt202.backend.entity.ProjectLike;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ProjectClosureRepository;
import com.cpt202.backend.repository.ProjectLikeRepository;
import com.cpt202.backend.repository.ProjectMemberRepository;
import com.cpt202.backend.repository.ProjectRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShowcaseService {

    private final AccountRepository accountRepository;
    private final ProjectRepository projectRepository;
    private final ProjectClosureRepository projectClosureRepository;
    private final ProjectLikeRepository projectLikeRepository;
    private final ProjectMemberRepository projectMemberRepository;

    public ShowcaseService(
        AccountRepository accountRepository,
        ProjectRepository projectRepository,
        ProjectClosureRepository projectClosureRepository,
        ProjectLikeRepository projectLikeRepository,
        ProjectMemberRepository projectMemberRepository
    ) {
        this.accountRepository = accountRepository;
        this.projectRepository = projectRepository;
        this.projectClosureRepository = projectClosureRepository;
        this.projectLikeRepository = projectLikeRepository;
        this.projectMemberRepository = projectMemberRepository;
    }

    @Transactional(readOnly = true)
    public Result<ShowcaseDashboardResponse> getShowcaseDashboard(Long accountId, String keyword, Integer year) {
        Account account = getAccount(accountId);
        Set<String> likedProjectCodes = projectLikeRepository.findProjectCodesByAccountId(accountId).stream()
            .collect(Collectors.toSet());
        Map<String, ProjectClosure> closureByProjectCode = projectClosureRepository.findAll().stream()
            .collect(Collectors.toMap(ProjectClosure::getProjectCode, closure -> closure));
        List<Project> allProjects = projectRepository.findAll().stream()
            .filter(p -> isShowcaseVisibleProject(p, closureByProjectCode.get(p.getProjectCode())))
            .toList();

        List<Integer> availableYears = allProjects.stream()
            .map(Project::getAcademicYear)
            .filter(Objects::nonNull)
            .distinct()
            .sorted(Comparator.reverseOrder())
            .toList();

        Map<Integer, Set<String>> excellentProjectCodesByYear = allProjects.stream()
            .filter(project -> project.getAcademicYear() != null)
            .collect(Collectors.groupingBy(
                Project::getAcademicYear,
                Collectors.collectingAndThen(Collectors.toList(), this::calculateTopProjectCodes)
            ));

        List<ShowcaseDashboardResponse.ProjectCard> projectCards = allProjects.stream()
            .filter(p -> matchesKeyword(p, keyword))
            .filter(p -> year == null || Objects.equals(p.getAcademicYear(), year))
            .sorted(Comparator.comparing(Project::getLikesCount, Comparator.nullsLast(Comparator.reverseOrder())))
            .map(p -> {
                ProjectClosure closure = closureByProjectCode.get(p.getProjectCode());
                List<String> teamNames = projectMemberRepository.findByProjectProjectCode(p.getProjectCode()).stream()
                    .map(member -> member.getStudent().getName())
                    .filter(Objects::nonNull)
                    .toList();

                boolean liked = likedProjectCodes.contains(p.getProjectCode());
                boolean isExcellent = p.getAcademicYear() != null
                    && excellentProjectCodesByYear.getOrDefault(p.getAcademicYear(), Set.of()).contains(p.getProjectCode());

                return ShowcaseDashboardResponse.ProjectCard.builder()
                    .projectCode(p.getProjectCode())
                    .title(p.getTitle())
                    .summary(showcaseSummary(p, closure))
                    .department(p.getTeacher().getDepartment())
                    .supervisor("Prof. " + p.getTeacher().getName())
                    .tags(p.getTags() != null ? p.getTags() : List.of())
                    .team(teamNames)
                    .year(p.getAcademicYear() != null ? p.getAcademicYear() : 2025)
                    .likes(p.getLikesCount() != null ? p.getLikesCount() : 0)
                    .liked(liked)
                    .isExcellent(isExcellent)
                    .cover(showcasePosterUrl(p, closure))
                    .build();
            })
            .toList();

        if (account.getIdentity() != AccountIdentity.STUDENT && account.getIdentity() != AccountIdentity.TEACHER) {
            return Result.failure(403, "Only student or teacher accounts can view the showcase");
        }

        return Result.success("Showcase dashboard fetched", ShowcaseDashboardResponse.builder()
            .availableYears(availableYears)
            .projects(projectCards)
            .build());
    }

    @Transactional
    public Result<Void> likeShowcaseProject(Long accountId, String projectCode) {
        Account account = getShowcaseLikeAccount(accountId);
        Project project = getCompletedShowcaseProject(projectCode);
        if (!projectLikeRepository.existsByAccountAccountIdAndProjectProjectCode(account.getAccountId(), projectCode)) {
            projectLikeRepository.save(ProjectLike.builder().account(account).project(project).build());
            project.setLikesCount(Math.toIntExact(projectLikeRepository.countByProjectProjectCode(projectCode)));
            projectRepository.save(project);
        }
        return Result.success("Project liked", null);
    }

    @Transactional
    public Result<Void> unlikeShowcaseProject(Long accountId, String projectCode) {
        Account account = getShowcaseLikeAccount(accountId);
        Project project = getCompletedShowcaseProject(projectCode);
        projectLikeRepository.deleteByAccountAccountIdAndProjectProjectCode(account.getAccountId(), projectCode);
        project.setLikesCount(Math.toIntExact(projectLikeRepository.countByProjectProjectCode(projectCode)));
        projectRepository.save(project);
        return Result.success("Project unliked", null);
    }

    private Account getShowcaseLikeAccount(Long accountId) {
        Account account = getAccount(accountId);
        if (account.getIdentity() != AccountIdentity.STUDENT && account.getIdentity() != AccountIdentity.TEACHER) {
            throw new IllegalArgumentException("Only student or teacher accounts can like showcase projects");
        }
        return account;
    }

    private Project getCompletedShowcaseProject(String projectCode) {
        Project project = projectRepository.findById(projectCode)
            .orElseThrow(() -> new IllegalArgumentException("Project not found"));
        ProjectClosure closure = projectClosureRepository.findById(projectCode).orElse(null);
        if (!isShowcaseVisibleProject(project, closure)) {
            throw new IllegalArgumentException("Showcase project not found");
        }
        return project;
    }

    private boolean isShowcaseVisibleProject(Project project, ProjectClosure closure) {
        if (project == null || isBlank(showcasePosterUrl(project, closure))) {
            return false;
        }
        return project.getStatus() == ProjectStatus.COMPLETED
            || (closure != null && Boolean.TRUE.equals(closure.getPosterPublished()) && !isBlank(closure.getPosterUrl()));
    }

    private String showcasePosterUrl(Project project, ProjectClosure closure) {
        if (closure != null && Boolean.TRUE.equals(closure.getPosterPublished()) && !isBlank(closure.getPosterUrl())) {
            return closure.getPosterUrl();
        }
        return project == null ? null : project.getPosterUrl();
    }

    private String showcaseSummary(Project project, ProjectClosure closure) {
        if (closure != null && Boolean.TRUE.equals(closure.getPosterPublished()) && !isBlank(closure.getProjectSummary())) {
            return closure.getProjectSummary();
        }
        return project == null ? null : project.getDescription();
    }

    private Set<String> calculateTopProjectCodes(List<Project> projects) {
        List<Project> sortedProjects = projects.stream()
            .sorted(Comparator.comparing(Project::getLikesCount, Comparator.nullsLast(Comparator.reverseOrder())))
            .toList();
        int topCount = Math.max(1, (int) Math.ceil(sortedProjects.size() * 0.05d));
        return sortedProjects.stream()
            .limit(topCount)
            .map(Project::getProjectCode)
            .collect(Collectors.toSet());
    }

    private boolean matchesKeyword(Project project, String keyword) {
        if (isBlank(keyword)) {
            return true;
        }
        String normalized = keyword.toLowerCase(java.util.Locale.ROOT);
        return containsIgnoreCase(project.getTitle(), normalized)
            || containsIgnoreCase(project.getDescription(), normalized)
            || containsIgnoreCase(project.getTeacher().getName(), normalized)
            || containsIgnoreCase(joinText(project.getRequiredSkills()), normalized)
            || containsIgnoreCase(joinText(project.getTags()), normalized);
    }

    private String joinText(List<String> values) {
        return optionalStringList(values).stream().collect(Collectors.joining(" "));
    }

    private boolean containsIgnoreCase(String source, String needle) {
        if (isBlank(needle)) {
            return true;
        }
        return source != null && source.toLowerCase(java.util.Locale.ROOT).contains(needle.toLowerCase(java.util.Locale.ROOT));
    }

    private <T> List<T> optionalList(List<T> values) {
        return values == null ? List.of() : values;
    }

    private List<String> optionalStringList(List<String> values) {
        return optionalList(values).stream().filter(Objects::nonNull).toList();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private Account getAccount(Long accountId) {
        return accountRepository.findById(accountId).orElseThrow(() -> new IllegalArgumentException("Account not found"));
    }
}
