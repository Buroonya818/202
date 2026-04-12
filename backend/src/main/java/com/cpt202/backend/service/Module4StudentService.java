package com.cpt202.backend.service;

import com.cpt202.backend.dto.module4.CreateProjectRequestRequest;
import com.cpt202.backend.dto.module4.ProjectRequestResponse;
import com.cpt202.backend.dto.module4.ProjectSearchCriteria;
import com.cpt202.backend.dto.module4.ProjectSearchCriteriaResponse;
import com.cpt202.backend.dto.module4.ProjectSearchFacetsResponse;
import com.cpt202.backend.dto.module4.ProjectTopicDetailResponse;
import com.cpt202.backend.dto.module4.ProjectTopicSearchResponse;
import com.cpt202.backend.dto.module4.ProjectTopicSummaryResponse;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.exception.Module4ApiException;
import com.cpt202.backend.policy.ProjectRequestStatePolicy;
import com.cpt202.backend.policy.ProjectTopicStatePolicy;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.ProjectRepository;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeSet;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class Module4StudentService {

    private static final List<String> SORT_FIELDS = List.of(
        "updatedAt",
        "createdAt",
        "title",
        "department",
        "topicArea",
        "cycleCode"
    );

    private final ProjectRepository projectRepository;
    private final ApplicationRepository applicationRepository;
    private final AccountRepository accountRepository;
    private final int maxActiveRequests;
    private final int defaultPageSize;
    private final int maxPageSize;
    private final ActionRateLimitService actionRateLimitService;

    public Module4StudentService(
        ProjectRepository projectRepository,
        ApplicationRepository applicationRepository,
        AccountRepository accountRepository,
        ActionRateLimitService actionRateLimitService,
        @Value("${app.module4.max-active-requests:5}") int maxActiveRequests,
        @Value("${app.module4.default-page-size:10}") int defaultPageSize,
        @Value("${app.module4.max-page-size:50}") int maxPageSize
    ) {
        this.projectRepository = projectRepository;
        this.applicationRepository = applicationRepository;
        this.accountRepository = accountRepository;
        this.actionRateLimitService = actionRateLimitService;
        this.maxActiveRequests = maxActiveRequests;
        this.defaultPageSize = defaultPageSize;
        this.maxPageSize = maxPageSize;
    }

    public ProjectTopicSearchResponse browseProjects(ProjectSearchCriteria criteria, HttpServletRequest request) {
        requireStudent(request);
        ResolvedCriteria resolved = resolve(criteria);

        List<Project> projects = projectRepository.findByStatus(ProjectStatus.AVAILABLE).stream()
            .filter(project -> matches(project, resolved))
            .sorted(buildComparator(resolved))
            .toList();

        int totalItems = projects.size();
        int totalPages = totalItems == 0 ? 0 : (int) Math.ceil((double) totalItems / resolved.pageSize());
        int fromIndex = Math.min(resolved.page() * resolved.pageSize(), totalItems);
        int toIndex = Math.min(fromIndex + resolved.pageSize(), totalItems);

        return ProjectTopicSearchResponse.builder()
            .items(projects.subList(fromIndex, toIndex).stream().map(this::toSummaryResponse).toList())
            .criteria(ProjectSearchCriteriaResponse.builder()
                .keyword(resolved.keyword())
                .topicArea(resolved.topicArea())
                .department(resolved.department())
                .tags(resolved.tags())
                .sortBy(resolved.sortBy())
                .sortDirection(resolved.sortDirection())
                .page(resolved.page())
                .pageSize(resolved.pageSize())
                .build())
            .facets(buildSearchFacets())
            .totalItems(totalItems)
            .totalPages(totalPages)
            .hasNext(toIndex < totalItems)
            .hasPrevious(resolved.page() > 0 && totalItems > 0)
            .build();
    }

    public ProjectTopicDetailResponse getProjectDetail(String projectId, HttpServletRequest request) {
        requireStudent(request);
        Project project = projectRepository.findById(projectId)
            .orElseThrow(() -> Module4ApiException.notFound(
                "project_not_found",
                "Project topic not found or no longer available.",
                List.of("projectId=" + projectId),
                "Return to the search results and choose another available topic."
            ));

        if (!ProjectTopicStatePolicy.canStudentDiscover(project.getStatus())) {
            throw Module4ApiException.notFound(
                "project_not_found",
                "Project topic not found or no longer available.",
                List.of("projectId=" + projectId, "status=" + project.getStatus().name()),
                "Return to the search results and choose another available topic."
            );
        }
        return toDetailResponse(project);
    }

    @Transactional
    public ProjectRequestResponse createRequest(CreateProjectRequestRequest requestPayload, HttpServletRequest request) {
        Account studentAccount = requireStudent(request);
        Student student = requireStudentProfile(studentAccount);
        NormalizedRequest payload = normalizeRequestPayload(requestPayload);
        actionRateLimitService.assertAllowed(
            studentAccount.getAccountId(),
            "MODULE4_REQUEST_CREATE",
            payload.projectId(),
            2,
            10 * 60,
            "You are submitting requests too frequently. Please wait before trying again."
        );

        validateResumeRef(payload.selectedResumeRef());
        validateResumeOwnership(studentAccount, student, payload.selectedResumeRef());

        Project project = projectRepository.findById(payload.projectId())
            .orElseThrow(() -> Module4ApiException.notFound(
                "project_not_found",
                "The selected project could not be found.",
                List.of("projectId=" + payload.projectId()),
                "Refresh the project list and choose an available topic again."
            ));

        validateProjectAvailability(project);
        validateStudentEligibility(student, project);

        Application application = new Application();
        application.setProject(project);
        application.setTeacher(project.getTeacher());
        application.setStudent(student);
        application.setStatus(ApplicationStatus.PENDING);
        application.setSelectedResumeRef(payload.selectedResumeRef());
        application.setSelectedResumeLabel(payload.selectedResumeLabel());
        application.setMotivation(payload.motivation());
        application.setNote(payload.note());
        application.setCoverLetter(truncate(payload.motivation(), 1000));

        try {
            return toRequestResponse(applicationRepository.save(application));
        } catch (DataIntegrityViolationException exception) {
            throw Module4ApiException.conflict(
                "duplicate_request",
                "You already have a request for this topic.",
                List.of("projectId=" + project.getProjectCode()),
                "Review your request history or choose another available topic."
            );
        }
    }

    public List<ProjectRequestResponse> getMyRequests(HttpServletRequest request) {
        Student student = requireStudentProfile(requireStudent(request));
        return applicationRepository.findByStudentStudentIdOrderByCreatedAtDesc(student.getStudentId()).stream()
            .map(this::toRequestResponse)
            .toList();
    }

    @Transactional
    public ProjectRequestResponse withdrawRequest(Long requestId, HttpServletRequest request) {
        Student student = requireStudentProfile(requireStudent(request));
        Object rawAccountId = request.getAttribute("currentAccountId");
        Long accountId = rawAccountId instanceof Number number ? number.longValue() : null;
        actionRateLimitService.assertAllowed(
            accountId,
            "MODULE4_REQUEST_WITHDRAW",
            "REQ:" + requestId,
            2,
            10 * 60,
            "You are withdrawing this request too frequently. Please wait before trying again."
        );
        Application application = applicationRepository.findByApplicationIdAndStudentStudentId(requestId, student.getStudentId())
            .orElseThrow(() -> Module4ApiException.notFound(
                "request_not_found",
                "The selected request record was not found.",
                List.of("requestId=" + requestId),
                "Refresh your request history and try again."
            ));

        if (!ProjectRequestStatePolicy.canWithdraw(application.getStatus())) {
            throw Module4ApiException.conflict(
                "request_not_withdrawable",
                "Only pending requests can be withdrawn.",
                List.of("currentStatus=" + application.getStatus().name()),
                "Choose a request that is still pending review."
            );
        }

        application.setStatus(ApplicationStatus.WITHDRAWN);
        application.setWithdrawnAt(LocalDateTime.now());
        return toRequestResponse(application);
    }

    private Account requireStudent(HttpServletRequest request) {
        Object rawAccountId = request.getAttribute("currentAccountId");
        if (!(rawAccountId instanceof Number number)) {
            throw Module4ApiException.unauthorized(
                "auth_required",
                "Authentication is required.",
                List.of("The Module 4 student workflow is available only to signed-in student users."),
                "Log in as a student and try the action again."
            );
        }

        Long accountId = number.longValue();
        Account account = accountRepository.findById(accountId).orElseThrow(() -> Module4ApiException.unauthorized(
            "auth_required",
            "The current user session is no longer valid.",
            List.of("accountId=" + accountId),
            "Log in again to refresh your session."
        ));

        if (account.getIdentity() != AccountIdentity.STUDENT) {
            throw Module4ApiException.forbidden(
                "access_denied",
                "Only student users can access Module 4 student APIs.",
                List.of("currentRole=" + account.getIdentity().name()),
                "Sign in with a student account to continue."
            );
        }
        return account;
    }

    private Student requireStudentProfile(Account account) {
        if (account.getStudent() == null) {
            throw Module4ApiException.forbidden(
                "access_denied",
                "The current student account is missing its linked student profile.",
                List.of("accountId=" + account.getAccountId()),
                "Repair the student account linkage before using Module 4."
            );
        }
        return account.getStudent();
    }

    private ResolvedCriteria resolve(ProjectSearchCriteria criteria) {
        String keyword = normalize(criteria == null ? null : criteria.getKeyword());
        String topicArea = normalize(criteria == null ? null : criteria.getTopicArea());
        String department = normalize(criteria == null ? null : criteria.getDepartment());
        List<String> tags = normalizeTags(criteria == null ? null : criteria.getTags());
        String sortBy = normalizeSortBy(criteria == null ? null : criteria.getSortBy());
        String sortDirection = normalizeSortDirection(criteria == null ? null : criteria.getSortDirection());
        int page = normalizePage(criteria == null ? null : criteria.getPage());
        int pageSize = normalizePageSize(criteria == null ? null : criteria.getPageSize());
        return new ResolvedCriteria(keyword, topicArea, department, tags, sortBy, sortDirection, page, pageSize);
    }

    private boolean matches(Project project, ResolvedCriteria criteria) {
        if (criteria.keyword() != null && !matchesKeyword(project, criteria.keyword())) {
            return false;
        }
        if (criteria.topicArea() != null && !criteria.topicArea().equalsIgnoreCase(getTopicArea(project))) {
            return false;
        }
        if (criteria.department() != null && !criteria.department().equalsIgnoreCase(getDepartment(project))) {
            return false;
        }
        return criteria.tags().isEmpty() || criteria.tags().stream().anyMatch(normalizeTags(project.getTags())::contains);
    }

    private boolean matchesKeyword(Project project, String keyword) {
        String pattern = keyword.toLowerCase(Locale.ROOT);
        return List.of(
                project.getTitle(),
                project.getDescription(),
                getKeywords(project),
                getDepartment(project),
                getTopicArea(project),
                getSupervisorName(project),
                joinValues(project.getTags()),
                joinValues(project.getRequiredSkills())
            ).stream()
            .filter(Objects::nonNull)
            .map(value -> value.toLowerCase(Locale.ROOT))
            .anyMatch(value -> value.contains(pattern));
    }

    private Comparator<Project> buildComparator(ResolvedCriteria criteria) {
        Comparator<Project> primary = switch (criteria.sortBy()) {
            case "createdAt" -> Comparator.comparing(Project::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()));
            case "title" -> Comparator.comparing(Project::getTitle, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
            case "department" -> Comparator.comparing(this::getDepartment, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
            case "topicArea" -> Comparator.comparing(this::getTopicArea, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
            case "cycleCode" -> Comparator.comparing(this::getCycleCode, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
            default -> Comparator.comparing(Project::getUpdatedAt, Comparator.nullsLast(Comparator.naturalOrder()));
        };
        if ("desc".equals(criteria.sortDirection())) {
            primary = primary.reversed();
        }
        return primary
            .thenComparing(Project::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(Project::getProjectCode, Comparator.nullsLast(Comparator.reverseOrder()));
    }

    private ProjectSearchFacetsResponse buildSearchFacets() {
        List<Project> projects = projectRepository.findByStatus(ProjectStatus.AVAILABLE);
        return ProjectSearchFacetsResponse.builder()
            .topicAreas(toSortedDistinct(projects.stream().map(this::getTopicArea).toList()))
            .departments(toSortedDistinct(projects.stream().map(this::getDepartment).toList()))
            .tags(toSortedDistinct(projects.stream().flatMap(project -> parseTags(project.getTags()).stream()).toList()))
            .supportedSortBy(SORT_FIELDS)
            .build();
    }

    private List<String> toSortedDistinct(List<String> values) {
        TreeSet<String> sorted = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        values.stream().filter(Objects::nonNull).map(String::trim).filter(value -> !value.isBlank()).forEach(sorted::add);
        return new ArrayList<>(sorted);
    }

    private void validateResumeRef(String selectedResumeRef) {
        if (selectedResumeRef == null || !selectedResumeRef.startsWith("resume://")) {
            throw Module4ApiException.badRequest(
                "resume_ref_invalid",
                "Resume reference must use the placeholder format resume://{owner}/{label}.",
                List.of("selectedResumeRef=" + selectedResumeRef),
                "Choose a valid resume reference before submitting the request."
            );
        }
        String remainder = selectedResumeRef.substring("resume://".length());
        int index = remainder.indexOf('/');
        if (index <= 0 || index == remainder.length() - 1) {
            throw Module4ApiException.badRequest(
                "resume_ref_invalid",
                "Resume reference format is incomplete.",
                List.of("selectedResumeRef=" + selectedResumeRef),
                "Use a reference like resume://your-username/default."
            );
        }
    }

    private void validateResumeOwnership(Account account, Student student, String selectedResumeRef) {
        String owner = selectedResumeRef.substring("resume://".length(), selectedResumeRef.indexOf('/', "resume://".length()));
        if (!owner.equalsIgnoreCase(account.getUsername()) && !owner.equals(String.valueOf(student.getStudentId()))) {
            throw Module4ApiException.forbidden(
                "resume_not_owned_by_student",
                "The selected resume reference does not belong to the current student.",
                List.of("resumeOwner=" + owner, "currentStudent=" + account.getUsername()),
                "Choose one of your own resume references and submit again."
            );
        }
    }

    private void validateProjectAvailability(Project project) {
        if (!ProjectTopicStatePolicy.canStudentApply(project.getStatus())) {
            throw Module4ApiException.conflict(
                "project_not_available",
                "This project is no longer open for application.",
                List.of("projectStatus=" + project.getStatus().name()),
                "Return to the search results and choose another available topic."
            );
        }
    }

    private void validateStudentEligibility(Student student, Project project) {
        if (applicationRepository.existsByStudentStudentIdAndStatusIn(
            student.getStudentId(),
            List.of(ApplicationStatus.ACCEPTED, ApplicationStatus.PROVISIONAL_ACCEPTED)
        )) {
            throw Module4ApiException.conflict(
                "accepted_project_exists",
                "You already have an accepted project request.",
                List.of("studentId=" + student.getStudentId()),
                "Review your accepted topic before creating a new request."
            );
        }
        if (applicationRepository.existsByStudentStudentIdAndProjectProjectCode(student.getStudentId(), project.getProjectCode())) {
            throw Module4ApiException.conflict(
                "duplicate_request",
                "You already have a request for this topic.",
                List.of("projectId=" + project.getProjectCode()),
                "Review your request history or choose another available topic."
            );
        }
        long activeRequests = applicationRepository.countByStudentStudentIdAndStatusIn(
            student.getStudentId(),
            List.of(
                ApplicationStatus.PENDING,
                ApplicationStatus.PROVISIONAL_ACCEPTED,
                ApplicationStatus.ACCEPTED
            )
        );
        if (activeRequests >= maxActiveRequests) {
            throw Module4ApiException.conflict(
                "request_limit_exceeded",
                "You have reached the maximum number of active requests.",
                List.of("activeRequests=" + activeRequests, "limit=" + maxActiveRequests),
                "Withdraw a pending request or wait for a decision before applying again."
            );
        }
    }

    private ProjectTopicSummaryResponse toSummaryResponse(Project project) {
        return ProjectTopicSummaryResponse.builder()
            .id(project.getProjectCode())
            .title(project.getTitle())
            .topicArea(getTopicArea(project))
            .department(getDepartment(project))
            .cycleCode(getCycleCode(project))
            .status(project.getStatus())
            .supervisorName(getSupervisorName(project))
            .keywords(getKeywords(project))
            .tags(parseTags(project.getTags()))
            .canApply(ProjectTopicStatePolicy.canStudentApply(project.getStatus()))
            .statusMessage(ProjectTopicStatePolicy.statusMessage(project.getStatus()))
            .statusBadgeTone(ProjectTopicStatePolicy.badgeTone(project.getStatus()))
            .allowedStudentActions(ProjectTopicStatePolicy.allowedStudentActions(project.getStatus()))
            .build();
    }

    private ProjectTopicDetailResponse toDetailResponse(Project project) {
        return ProjectTopicDetailResponse.builder()
            .id(project.getProjectCode())
            .title(project.getTitle())
            .description(project.getDescription())
            .keywords(getKeywords(project))
            .topicArea(getTopicArea(project))
            .department(getDepartment(project))
            .cycleCode(getCycleCode(project))
            .status(project.getStatus())
            .supervisorName(getSupervisorName(project))
            .tags(parseTags(project.getTags()))
            .canApply(ProjectTopicStatePolicy.canStudentApply(project.getStatus()))
            .statusMessage(ProjectTopicStatePolicy.statusMessage(project.getStatus()))
            .statusBadgeTone(ProjectTopicStatePolicy.badgeTone(project.getStatus()))
            .allowedStudentActions(ProjectTopicStatePolicy.allowedStudentActions(project.getStatus()))
            .createdAt(project.getCreatedAt())
            .updatedAt(project.getUpdatedAt())
            .build();
    }

    private ProjectRequestResponse toRequestResponse(Application application) {
        return ProjectRequestResponse.builder()
            .id(application.getApplicationId())
            .projectId(application.getProject().getProjectCode())
            .projectTitle(application.getProject().getTitle())
            .cycleCode(getCycleCode(application.getProject()))
            .status(application.getStatus())
            .selectedResumeRef(application.getSelectedResumeRef())
            .selectedResumeLabel(application.getSelectedResumeLabel())
            .motivation(application.getMotivation())
            .note(application.getNote())
            .createdAt(application.getCreatedAt())
            .updatedAt(application.getUpdatedAt())
            .withdrawnAt(application.getWithdrawnAt())
            .canWithdraw(ProjectRequestStatePolicy.canWithdraw(application.getStatus()))
            .statusMessage(ProjectRequestStatePolicy.statusMessage(application.getStatus()))
            .statusBadgeTone(ProjectRequestStatePolicy.badgeTone(application.getStatus()))
            .allowedStudentActions(ProjectRequestStatePolicy.allowedStudentActions(application.getStatus()))
            .build();
    }

    private String getKeywords(Project project) {
        return project.getKeywords() == null || project.getKeywords().isBlank()
            ? joinValues(project.getRequiredSkills())
            : project.getKeywords();
    }

    private String getTopicArea(Project project) {
        if (project.getTopicArea() != null && !project.getTopicArea().isBlank()) {
            return project.getTopicArea();
        }
        if (project.getTags() != null && !project.getTags().isEmpty()) {
            return project.getTags().get(0);
        }
        if (project.getRequiredSkills() != null && !project.getRequiredSkills().isEmpty()) {
            return project.getRequiredSkills().get(0);
        }
        return "General";
    }

    private String getDepartment(Project project) {
        return project.getTeacher() == null || project.getTeacher().getDepartment() == null
            ? "Unassigned"
            : project.getTeacher().getDepartment();
    }

    private String getCycleCode(Project project) {
        return project.getCycleCode() == null || project.getCycleCode().isBlank()
            ? "2026-Spring"
            : project.getCycleCode();
    }

    private String getSupervisorName(Project project) {
        return project.getTeacher() == null ? null : project.getTeacher().getName();
    }

    private String joinValues(List<String> values) {
        if (values == null || values.isEmpty()) {
            return null;
        }
        return values.stream()
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(value -> !value.isBlank())
            .reduce((left, right) -> left + ", " + right)
            .orElse(null);
    }

    private List<String> parseTags(List<String> rawTags) {
        if (rawTags == null || rawTags.isEmpty()) {
            return List.of();
        }
        return rawTags.stream()
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(tag -> !tag.isBlank())
            .collect(java.util.stream.Collectors.collectingAndThen(
                java.util.stream.Collectors.toCollection(LinkedHashSet::new),
                ArrayList::new
            ));
    }

    private List<String> normalizeTags(List<String> rawTags) {
        if (rawTags == null || rawTags.isEmpty()) {
            return List.of();
        }
        return rawTags.stream()
            .filter(Objects::nonNull)
            .flatMap(value -> Arrays.stream(value.split(",")))
            .map(String::trim)
            .filter(tag -> !tag.isBlank())
            .map(tag -> tag.toLowerCase(Locale.ROOT))
            .distinct()
            .toList();
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String normalizeSortBy(String sortBy) {
        if (sortBy == null || sortBy.isBlank()) {
            return "updatedAt";
        }
        return SORT_FIELDS.stream()
            .filter(field -> field.equalsIgnoreCase(sortBy.trim()))
            .findFirst()
            .orElseThrow(() -> Module4ApiException.badRequest(
                "invalid_search_criteria",
                "Unsupported sort field.",
                List.of("sortBy=" + sortBy.trim(), "supported=" + String.join(", ", SORT_FIELDS)),
                "Choose one of the supported sort fields and search again."
            ));
    }

    private String normalizeSortDirection(String sortDirection) {
        if (sortDirection == null || sortDirection.isBlank()) {
            return "desc";
        }
        String normalized = sortDirection.trim().toLowerCase(Locale.ROOT);
        if (!normalized.equals("asc") && !normalized.equals("desc")) {
            throw Module4ApiException.badRequest(
                "invalid_search_criteria",
                "Sort direction must be asc or desc.",
                List.of("sortDirection=" + normalized),
                "Choose either ascending or descending sort order."
            );
        }
        return normalized;
    }

    private int normalizePage(Integer page) {
        int resolved = page == null ? 0 : page;
        if (resolved < 0) {
            throw Module4ApiException.badRequest(
                "invalid_search_criteria",
                "Page must be zero or greater.",
                List.of("page=" + resolved),
                "Choose page 0 or a later results page."
            );
        }
        return resolved;
    }

    private int normalizePageSize(Integer pageSize) {
        int resolved = pageSize == null ? defaultPageSize : pageSize;
        if (resolved < 1 || resolved > maxPageSize) {
            throw Module4ApiException.badRequest(
                "invalid_search_criteria",
                "Page size is outside the supported range.",
                List.of("pageSize=" + resolved, "min=1", "max=" + maxPageSize),
                "Choose a page size within the supported range."
            );
        }
        return resolved;
    }

    private NormalizedRequest normalizeRequestPayload(CreateProjectRequestRequest request) {
        return new NormalizedRequest(
            normalize(request.getProjectId()),
            normalize(request.getSelectedResumeRef()),
            normalize(request.getSelectedResumeLabel()),
            normalize(request.getMotivation()),
            normalize(request.getNote())
        );
    }

    private String truncate(String value, int maxLength) {
        return value == null || value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private record ResolvedCriteria(
        String keyword,
        String topicArea,
        String department,
        List<String> tags,
        String sortBy,
        String sortDirection,
        int page,
        int pageSize
    ) {
    }

    private record NormalizedRequest(
        String projectId,
        String selectedResumeRef,
        String selectedResumeLabel,
        String motivation,
        String note
    ) {
    }
}
