package com.cpt202.backend.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.AssignRoleRequest;
import com.cpt202.backend.dto.flow.InterviewInviteRequest;
import com.cpt202.backend.dto.flow.InterviewResponseRequest;
import com.cpt202.backend.dto.flow.OfferBatchRequest;
import com.cpt202.backend.dto.flow.OfferDecisionRequest;
import com.cpt202.backend.dto.flow.StudentDashboardResponse;
import com.cpt202.backend.dto.flow.SubmitApplicationRequest;
import com.cpt202.backend.dto.flow.TeacherDashboardResponse;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectMember;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ProjectMemberRole;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.ProjectMemberRepository;
import com.cpt202.backend.repository.ProjectRepository;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SelectionFlowService {

    private static final int MAX_ACTIVE_APPLICATIONS = 5;

    private final AccountRepository accountRepository;
    private final ProjectRepository projectRepository;
    private final ApplicationRepository applicationRepository;
    private final ProjectMemberRepository projectMemberRepository;

    public SelectionFlowService(
        AccountRepository accountRepository,
        ProjectRepository projectRepository,
        ApplicationRepository applicationRepository,
        ProjectMemberRepository projectMemberRepository
    ) {
        this.accountRepository = accountRepository;
        this.projectRepository = projectRepository;
        this.applicationRepository = applicationRepository;
        this.projectMemberRepository = projectMemberRepository;
    }

    @Transactional(readOnly = true)
    public Result<StudentDashboardResponse> getStudentDashboard(
        Long accountId,
        String keyword,
        String department,
        String tag,
        String teacherName,
        Integer quota
    ) {
        Student student = getStudentByAccount(accountId);
        List<Project> allProjects = projectRepository.findAll()
            .stream()
            .sorted(Comparator.comparing(Project::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
            .toList();

        List<Application> applications = applicationRepository.findByStudentStudentId(student.getStudentId())
            .stream()
            .sorted(Comparator.comparing(Application::getApplyTime).reversed())
            .toList();
        var applicationByProjectCode = applications.stream()
            .collect(Collectors.toMap(app -> app.getProject().getProjectCode(), app -> app, (left, right) -> right));

        List<ProjectMember> memberships = projectMemberRepository.findByStudentStudentId(student.getStudentId())
            .stream()
            .sorted(Comparator.comparing(ProjectMember::getJoinTime).reversed())
            .toList();
        Set<String> joinedProjectCodes = memberships.stream()
            .map(member -> member.getProject().getProjectCode())
            .collect(Collectors.toSet());

        List<Project> filteredProjects = allProjects.stream()
            .filter(project -> matchesKeyword(project, keyword))
            .filter(project -> isBlank(department) || containsIgnoreCase(project.getTeacher().getDepartment(), department))
            .filter(project -> isBlank(tag) || containsIgnoreCase(joinText(project.getTags()), tag))
            .filter(project -> isBlank(teacherName) || containsIgnoreCase(project.getTeacher().getName(), teacherName))
            .filter(project -> quota == null || Objects.equals(project.getCapacity(), quota))
            .toList();

        int activeApplicationCount = (int) applications.stream().filter(this::isActiveApplication).count();
        boolean hasAcceptedOffer = !memberships.isEmpty();
        boolean slided = !hasAcceptedOffer && !applications.isEmpty() && applications.stream().allMatch(this::isTerminalForStudent);

        StudentDashboardResponse response = StudentDashboardResponse.builder()
            .student(
                StudentDashboardResponse.StudentSummary.builder()
                    .studentId(student.getStudentId())
                    .name(student.getName())
                    .department(student.getDepartment())
                    .major(student.getMajor())
                    .grade(student.getGrade())
                    .skills(student.getSkills())
                    .resumeLinks(student.getResumeLinks())
                    .build()
            )
            .summary(
                StudentDashboardResponse.StudentFlowSummary.builder()
                    .activeApplicationCount(activeApplicationCount)
                    .remainingSlots(Math.max(0, MAX_ACTIVE_APPLICATIONS - activeApplicationCount))
                    .hasAcceptedOffer(hasAcceptedOffer)
                    .slided(slided)
                    .build()
            )
            .departments(allProjects.stream().map(project -> project.getTeacher().getDepartment()).filter(Objects::nonNull).distinct().sorted().toList())
            .tags(allProjects.stream().map(Project::getTags).filter(Objects::nonNull).flatMap(Collection::stream).distinct().sorted().toList())
            .teacherNames(allProjects.stream().map(project -> project.getTeacher().getName()).filter(Objects::nonNull).distinct().sorted().toList())
            .projects(
                filteredProjects.stream()
                    .map(project -> toStudentProjectCard(project, applicationByProjectCode.get(project.getProjectCode()), joinedProjectCodes.contains(project.getProjectCode())))
                    .toList()
            )
            .applications(applications.stream().map(this::toStudentApplicationCard).toList())
            .memberships(memberships.stream().map(this::toMemberCard).toList())
            .build();

        return Result.success("Student dashboard fetched", response);
    }

    @Transactional
    public Result<Void> submitApplication(Long accountId, SubmitApplicationRequest request) {
        Student student = getStudentByAccount(accountId);
        ensureStudentHasNoConfirmedOffer(student.getStudentId());

        Project project = projectRepository.findById(request.getProjectCode())
            .orElseThrow(() -> new IllegalArgumentException("Project not found"));

        if (applicationRepository.existsByStudentStudentIdAndProjectProjectCode(student.getStudentId(), project.getProjectCode())) {
            return Result.failure(400, "You have already applied to this project");
        }

        long activeCount = applicationRepository.findByStudentStudentId(student.getStudentId())
            .stream()
            .filter(this::isActiveApplication)
            .count();
        if (activeCount >= MAX_ACTIVE_APPLICATIONS) {
            return Result.failure(400, "A student can only keep 5 active applications");
        }

        if (student.getResumeLinks() == null || !student.getResumeLinks().contains(request.getSelectedResumeUrl())) {
            return Result.failure(400, "You must choose one of your existing resume links");
        }

        if (countWords(request.getMotivation()) >= 150) {
            return Result.failure(400, "Motivation must be fewer than 150 words");
        }

        Application application = Application.builder()
            .project(project)
            .teacher(project.getTeacher())
            .student(student)
            .applyTime(LocalDateTime.now())
            .status(ApplicationStatus.PENDING)
            .coverLetter(request.getMotivation().trim())
            .selectedResumeUrl(request.getSelectedResumeUrl().trim())
            .isGroupLeaderRequest(Boolean.TRUE.equals(request.getGroupLeaderRequest()))
            .assignedRole(Boolean.TRUE.equals(request.getGroupLeaderRequest()) ? ProjectMemberRole.GROUP_LEADER : ProjectMemberRole.MEMBER)
            .build();
        applicationRepository.save(application);

        return Result.success("Application submitted", null);
    }

    @Transactional
    public Result<Void> withdrawApplication(Long accountId, Long applicationId) {
        Student student = getStudentByAccount(accountId);
        Application application = getStudentOwnedApplication(student.getStudentId(), applicationId);
        if (application.getStatus() != ApplicationStatus.PENDING) {
            return Result.failure(400, "Only pending applications can be withdrawn");
        }

        application.setStatus(ApplicationStatus.WITHDRAWN);
        applicationRepository.save(application);
        return Result.success("Application withdrawn", null);
    }

    @Transactional
    public Result<Void> withdrawAllPendingApplications(Long accountId) {
        Student student = getStudentByAccount(accountId);
        List<Application> applications = applicationRepository.findByStudentStudentId(student.getStudentId());
        applications.stream()
            .filter(application -> application.getStatus() == ApplicationStatus.PENDING)
            .forEach(application -> application.setStatus(ApplicationStatus.WITHDRAWN));
        applicationRepository.saveAll(applications);
        return Result.success("All pending applications withdrawn", null);
    }

    @Transactional
    public Result<Void> respondInterview(Long accountId, Long applicationId, InterviewResponseRequest request) {
        Student student = getStudentByAccount(accountId);
        Application application = getStudentOwnedApplication(student.getStudentId(), applicationId);
        if (application.getStatus() != ApplicationStatus.INTERVIEW_INVITED) {
            return Result.failure(400, "This application is not waiting for interview feedback");
        }

        if (Boolean.TRUE.equals(request.getAccepted())) {
            if (isBlank(request.getSelectedSlot()) || application.getInterviewSlots() == null || !application.getInterviewSlots().contains(request.getSelectedSlot())) {
                return Result.failure(400, "You must choose one of the provided interview slots");
            }
            application.setSelectedInterviewSlot(request.getSelectedSlot());
            application.setStatus(ApplicationStatus.INTERVIEW_ACCEPTED);
        } else {
            application.setSelectedInterviewSlot(null);
            application.setStatus(ApplicationStatus.INTERVIEW_DECLINED);
        }

        applicationRepository.save(application);
        return Result.success("Interview response submitted", null);
    }

    @Transactional
    public Result<Void> decideOffer(Long accountId, Long applicationId, OfferDecisionRequest request) {
        Student student = getStudentByAccount(accountId);
        Application application = getStudentOwnedApplication(student.getStudentId(), applicationId);
        if (application.getStatus() != ApplicationStatus.OFFERED) {
            return Result.failure(400, "This application does not currently have an offer");
        }

        if (Boolean.TRUE.equals(request.getAccepted())) {
            application.setStatus(ApplicationStatus.ACCEPTED);
            applicationRepository.save(application);
            createOrUpdateMember(application);
            invalidateOtherApplications(student.getStudentId(), application.getApplicationId());
        } else {
            application.setStatus(ApplicationStatus.REJECTED);
            applicationRepository.save(application);
            cascadeOffer(application.getProject().getProjectCode());
        }

        syncProjectMemberCount(application.getProject().getProjectCode());
        return Result.success("Offer decision recorded", null);
    }

    @Transactional(readOnly = true)
    public Result<TeacherDashboardResponse> getTeacherDashboard(
        Long accountId,
        String projectCode,
        String department,
        String major,
        String grade
    ) {
        Teacher teacher = getTeacherByAccount(accountId);
        List<Project> projects = projectRepository.findByTeacherTeacherId(teacher.getTeacherId())
            .stream()
            .sorted(Comparator.comparing(Project::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
            .toList();
        Set<String> ownedProjectCodes = projects.stream().map(Project::getProjectCode).collect(Collectors.toSet());

        List<Application> applications = applicationRepository.findByTeacherTeacherId(teacher.getTeacherId())
            .stream()
            .filter(application -> ownedProjectCodes.contains(application.getProject().getProjectCode()))
            .filter(application -> isBlank(projectCode) || application.getProject().getProjectCode().equalsIgnoreCase(projectCode))
            .filter(application -> isBlank(department) || containsIgnoreCase(application.getStudent().getDepartment(), department))
            .filter(application -> isBlank(major) || containsIgnoreCase(application.getStudent().getMajor(), major))
            .filter(application -> isBlank(grade) || application.getStudent().getGrade().name().equalsIgnoreCase(grade))
            .sorted(Comparator.comparing(Application::getApplyTime).reversed())
            .toList();

        TeacherDashboardResponse response = TeacherDashboardResponse.builder()
            .teacher(
                TeacherDashboardResponse.TeacherSummary.builder()
                    .teacherId(teacher.getTeacherId())
                    .name(teacher.getName())
                    .department(teacher.getDepartment())
                    .email(teacher.getEmail())
                    .phone(teacher.getPhone())
                    .build()
            )
            .summary(
                TeacherDashboardResponse.TeacherFlowSummary.builder()
                    .totalApplications(applications.size())
                    .totalOffers((int) applications.stream().filter(this::isActiveOffer).count())
                    .totalAccepted((int) applications.stream().filter(application -> application.getStatus() == ApplicationStatus.ACCEPTED).count())
                    .totalWaitlisted((int) applications.stream().filter(application -> application.getStatus() == ApplicationStatus.WAITLISTED).count())
                    .build()
            )
            .departments(applications.stream().map(application -> application.getStudent().getDepartment()).filter(Objects::nonNull).distinct().sorted().toList())
            .majors(applications.stream().map(application -> application.getStudent().getMajor()).filter(Objects::nonNull).distinct().sorted().toList())
            .grades(applications.stream().map(application -> application.getStudent().getGrade().name()).distinct().sorted().toList())
            .projects(projects.stream().map(this::toTeacherProjectCard).toList())
            .applications(applications.stream().map(this::toTeacherApplicationCard).toList())
            .build();

        return Result.success("Teacher dashboard fetched", response);
    }

    @Transactional
    public Result<Void> inviteInterview(Long accountId, Long applicationId, InterviewInviteRequest request) {
        Teacher teacher = getTeacherByAccount(accountId);
        Application application = getTeacherOwnedApplication(teacher.getTeacherId(), applicationId);
        List<String> slots = sanitizeSlots(request.getSlots());
        if (slots.size() < 2) {
            return Result.failure(400, "At least two candidate interview slots are required");
        }

        application.setInterviewSlots(slots);
        application.setSelectedInterviewSlot(null);
        application.setStatus(ApplicationStatus.INTERVIEW_INVITED);
        applicationRepository.save(application);
        return Result.success("Interview invitation sent", null);
    }

    @Transactional
    public Result<Void> issueOffers(Long accountId, OfferBatchRequest request) {
        Teacher teacher = getTeacherByAccount(accountId);
        Project project = projectRepository.findById(request.getProjectCode())
            .orElseThrow(() -> new IllegalArgumentException("Project not found"));
        if (!Objects.equals(project.getTeacher().getTeacherId(), teacher.getTeacherId())) {
            return Result.failure(403, "You can only manage your own projects");
        }

        List<Application> projectApplications = applicationRepository.findByProjectProjectCode(project.getProjectCode());
        var applicationMap = projectApplications.stream()
            .collect(Collectors.toMap(Application::getApplicationId, application -> application));

        Set<Long> offerIds = new HashSet<>(optionalList(request.getOfferApplicationIds()));
        Set<Long> waitlistIds = new HashSet<>(optionalList(request.getWaitlistApplicationIds()));
        Set<Long> rejectIds = new HashSet<>(optionalList(request.getRejectApplicationIds()));
        if (!isDisjoint(offerIds, waitlistIds, rejectIds)) {
            return Result.failure(400, "The same application cannot appear in multiple decision lists");
        }

        int activeOfferCount = (int) projectApplications.stream().filter(this::isActiveOffer).count();
        int requestedNewOffers = (int) offerIds.stream()
            .map(applicationMap::get)
            .filter(Objects::nonNull)
            .filter(application -> !isActiveOffer(application))
            .count();
        int offerLimit = calculateOfferLimit(project.getCapacity());
        if (activeOfferCount + requestedNewOffers > offerLimit) {
            return Result.failure(400, "Offer count exceeds the 1.2x over-booking limit");
        }

        int waitingRank = 1;
        for (Long applicationId : waitlistIds) {
            Application application = applicationMap.get(applicationId);
            if (application == null) {
                return Result.failure(400, "Waitlist application does not belong to this project");
            }
            application.setStatus(ApplicationStatus.WAITLISTED);
            application.setWaitingRank(waitingRank++);
            application.setOfferExpireAt(null);
        }

        for (Long applicationId : offerIds) {
            Application application = applicationMap.get(applicationId);
            if (application == null) {
                return Result.failure(400, "Offer application does not belong to this project");
            }
            application.setStatus(ApplicationStatus.OFFERED);
            application.setWaitingRank(null);
            application.setOfferExpireAt(LocalDateTime.now().plusHours(48));
        }

        for (Long applicationId : rejectIds) {
            Application application = applicationMap.get(applicationId);
            if (application == null) {
                return Result.failure(400, "Rejected application does not belong to this project");
            }
            application.setStatus(ApplicationStatus.REJECTED);
            application.setWaitingRank(null);
            application.setOfferExpireAt(null);
        }

        applicationRepository.saveAll(projectApplications);
        return Result.success("Offer decisions saved", null);
    }

    @Transactional
    public Result<Void> assignRole(Long accountId, Long applicationId, AssignRoleRequest request) {
        Teacher teacher = getTeacherByAccount(accountId);
        Application application = getTeacherOwnedApplication(teacher.getTeacherId(), applicationId);
        if (!Set.of(ApplicationStatus.OFFERED, ApplicationStatus.ACCEPTED, ApplicationStatus.WAITLISTED).contains(application.getStatus())) {
            return Result.failure(400, "Roles can only be assigned to offered, accepted, or waitlisted applicants");
        }

        application.setAssignedRole(request.getRole());
        applicationRepository.save(application);

        if (application.getStatus() == ApplicationStatus.ACCEPTED) {
            projectMemberRepository.findByStudentStudentId(application.getStudent().getStudentId()).stream()
                .filter(member -> member.getProject().getProjectCode().equals(application.getProject().getProjectCode()))
                .findFirst()
                .ifPresent(member -> {
                    member.setRole(request.getRole());
                    projectMemberRepository.save(member);
                });
        }

        return Result.success("Role updated", null);
    }

    private StudentDashboardResponse.ProjectCard toStudentProjectCard(Project project, Application application, boolean joined) {
        boolean contactVisible = canStudentSeeTeacherContact(project.getTeacher(), joined);
        return StudentDashboardResponse.ProjectCard.builder()
            .projectCode(project.getProjectCode())
            .title(project.getTitle())
            .description(project.getDescription())
            .capacity(project.getCapacity())
            .currentMembers(project.getCurrentMembers())
            .raPositions(project.getRaPositions())
            .requiredSkills(project.getRequiredSkills())
            .tags(project.getTags())
            .teacher(
                StudentDashboardResponse.TeacherCard.builder()
                    .teacherId(project.getTeacher().getTeacherId())
                    .name(project.getTeacher().getName())
                    .department(project.getTeacher().getDepartment())
                    .profileSummary(project.getTeacher().getProfileSummary())
                    .avatarUrl(project.getTeacher().getAvatarUrl())
                    .email(contactVisible ? project.getTeacher().getEmail() : "Hidden until formal acceptance")
                    .phone(contactVisible ? project.getTeacher().getPhone() : "Hidden until formal acceptance")
                    .contactVisible(contactVisible)
                    .build()
            )
            .application(application == null ? null : toStudentApplicationCard(application))
            .build();
    }

    private StudentDashboardResponse.ApplicationCard toStudentApplicationCard(Application application) {
        return StudentDashboardResponse.ApplicationCard.builder()
            .applicationId(application.getApplicationId())
            .projectCode(application.getProject().getProjectCode())
            .projectTitle(application.getProject().getTitle())
            .teacherId(application.getTeacher().getTeacherId())
            .teacherName(application.getTeacher().getName())
            .status(application.getStatus())
            .selectedResumeUrl(application.getSelectedResumeUrl())
            .coverLetter(application.getCoverLetter())
            .groupLeaderRequest(application.getIsGroupLeaderRequest())
            .assignedRole(application.getAssignedRole())
            .interviewSlots(application.getInterviewSlots())
            .selectedInterviewSlot(application.getSelectedInterviewSlot())
            .waitingRank(application.getWaitingRank())
            .offerExpireAt(application.getOfferExpireAt())
            .applyTime(application.getApplyTime())
            .build();
    }

    private StudentDashboardResponse.MemberCard toMemberCard(ProjectMember member) {
        return StudentDashboardResponse.MemberCard.builder()
            .memberId(member.getMemberId())
            .projectCode(member.getProject().getProjectCode())
            .projectTitle(member.getProject().getTitle())
            .role(member.getRole())
            .joinTime(member.getJoinTime())
            .build();
    }

    private TeacherDashboardResponse.ProjectCard toTeacherProjectCard(Project project) {
        List<Application> applications = applicationRepository.findByProjectProjectCode(project.getProjectCode());
        return TeacherDashboardResponse.ProjectCard.builder()
            .projectCode(project.getProjectCode())
            .title(project.getTitle())
            .capacity(project.getCapacity())
            .currentMembers(project.getCurrentMembers())
            .offerLimit(calculateOfferLimit(project.getCapacity()))
            .activeOfferCount((int) applications.stream().filter(this::isActiveOffer).count())
            .waitlistCount((int) applications.stream().filter(application -> application.getStatus() == ApplicationStatus.WAITLISTED).count())
            .build();
    }

    private TeacherDashboardResponse.ApplicationCard toTeacherApplicationCard(Application application) {
        return TeacherDashboardResponse.ApplicationCard.builder()
            .applicationId(application.getApplicationId())
            .projectCode(application.getProject().getProjectCode())
            .projectTitle(application.getProject().getTitle())
            .status(application.getStatus())
            .assignedRole(application.getAssignedRole())
            .waitingRank(application.getWaitingRank())
            .offerExpireAt(application.getOfferExpireAt())
            .applyTime(application.getApplyTime())
            .selectedResumeUrl(application.getSelectedResumeUrl())
            .coverLetter(application.getCoverLetter())
            .interviewSlots(application.getInterviewSlots())
            .selectedInterviewSlot(application.getSelectedInterviewSlot())
            .student(
                TeacherDashboardResponse.StudentCard.builder()
                    .studentId(application.getStudent().getStudentId())
                    .name(application.getStudent().getName())
                    .department(application.getStudent().getDepartment())
                    .major(application.getStudent().getMajor())
                    .grade(application.getStudent().getGrade())
                    .skills(application.getStudent().getSkills())
                    .profileSummary(application.getStudent().getProfileSummary())
                    .build()
            )
            .build();
    }

    private void invalidateOtherApplications(Long studentId, Long acceptedApplicationId) {
        List<Application> applications = applicationRepository.findByStudentStudentId(studentId);
        for (Application application : applications) {
            if (Objects.equals(application.getApplicationId(), acceptedApplicationId)) {
                continue;
            }
            if (!Set.of(ApplicationStatus.ACCEPTED, ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN, ApplicationStatus.INVALIDATED).contains(application.getStatus())) {
                application.setStatus(ApplicationStatus.INVALIDATED);
                application.setOfferExpireAt(null);
                application.setWaitingRank(null);
            }
        }
        applicationRepository.saveAll(applications);
    }

    private void cascadeOffer(String projectCode) {
        List<Application> applications = applicationRepository.findByProjectProjectCode(projectCode);
        Optional<Application> nextWaitlisted = applications.stream()
            .filter(application -> application.getStatus() == ApplicationStatus.WAITLISTED)
            .sorted(Comparator.comparing(Application::getWaitingRank, Comparator.nullsLast(Integer::compareTo)))
            .findFirst();

        nextWaitlisted.ifPresent(application -> {
            application.setStatus(ApplicationStatus.OFFERED);
            application.setOfferExpireAt(LocalDateTime.now().plusHours(48));
            application.setWaitingRank(null);
            applicationRepository.save(application);
            resequenceWaitingList(projectCode);
        });
    }

    private void resequenceWaitingList(String projectCode) {
        List<Application> waitlisted = applicationRepository.findByProjectProjectCode(projectCode).stream()
            .filter(application -> application.getStatus() == ApplicationStatus.WAITLISTED)
            .sorted(Comparator.comparing(Application::getWaitingRank, Comparator.nullsLast(Integer::compareTo)))
            .toList();

        int rank = 1;
        for (Application application : waitlisted) {
            application.setWaitingRank(rank++);
        }
        applicationRepository.saveAll(waitlisted);
    }

    private void createOrUpdateMember(Application application) {
        Optional<ProjectMember> existingMember = projectMemberRepository.findByStudentStudentId(application.getStudent().getStudentId()).stream()
            .filter(member -> member.getProject().getProjectCode().equals(application.getProject().getProjectCode()))
            .findFirst();

        ProjectMember member = existingMember.orElseGet(() -> ProjectMember.builder()
            .project(application.getProject())
            .student(application.getStudent())
            .joinTime(LocalDateTime.now())
            .build());
        member.setRole(application.getAssignedRole() == null ? ProjectMemberRole.MEMBER : application.getAssignedRole());
        projectMemberRepository.save(member);
    }

    private void syncProjectMemberCount(String projectCode) {
        Project project = projectRepository.findById(projectCode).orElseThrow();
        int memberCount = projectMemberRepository.findByProjectProjectCode(projectCode).size();
        project.setCurrentMembers(memberCount);
        projectRepository.save(project);
    }

    private boolean isActiveOffer(Application application) {
        return application.getStatus() == ApplicationStatus.OFFERED || application.getStatus() == ApplicationStatus.ACCEPTED;
    }

    private boolean isActiveApplication(Application application) {
        return !Set.of(ApplicationStatus.WITHDRAWN, ApplicationStatus.REJECTED, ApplicationStatus.INVALIDATED, ApplicationStatus.ACCEPTED).contains(application.getStatus());
    }

    private boolean isTerminalForStudent(Application application) {
        return Set.of(ApplicationStatus.ACCEPTED, ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN, ApplicationStatus.INVALIDATED).contains(application.getStatus());
    }

    private int calculateOfferLimit(Integer capacity) {
        return (int) Math.floor((capacity == null ? 0 : capacity) * 1.2d);
    }

    private int countWords(String value) {
        if (value == null || value.isBlank()) {
            return 0;
        }
        return value.trim().split("\\s+").length;
    }

    private boolean canStudentSeeTeacherContact(Teacher teacher, boolean joined) {
        if (joined) {
            return true;
        }
        if (teacher.getPrivacySettings() == null) {
            return false;
        }
        // The seeded data stores visibility in a map; `show_email=true` is treated as the immediate-visibility flag.
        return Boolean.TRUE.equals(teacher.getPrivacySettings().get("show_email"));
    }

    private boolean matchesKeyword(Project project, String keyword) {
        if (isBlank(keyword)) {
            return true;
        }
        return containsIgnoreCase(project.getTitle(), keyword)
            || containsIgnoreCase(project.getDescription(), keyword)
            || containsIgnoreCase(joinText(project.getTags()), keyword)
            || containsIgnoreCase(joinText(project.getRequiredSkills()), keyword);
    }

    private String joinText(List<String> values) {
        return values == null ? "" : String.join(" ", values);
    }

    private boolean containsIgnoreCase(String source, String target) {
        return source != null && target != null && source.toLowerCase(Locale.ROOT).contains(target.toLowerCase(Locale.ROOT));
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private List<Long> optionalList(List<Long> values) {
        return values == null ? List.of() : values;
    }

    private boolean isDisjoint(Set<Long> first, Set<Long> second, Set<Long> third) {
        Set<Long> merged = new HashSet<>();
        merged.addAll(first);
        merged.addAll(second);
        merged.addAll(third);
        return merged.size() == first.size() + second.size() + third.size();
    }

    private List<String> sanitizeSlots(List<String> slots) {
        if (slots == null) {
            return List.of();
        }
        return slots.stream().filter(Objects::nonNull).map(String::trim).filter(value -> !value.isBlank()).distinct().toList();
    }

    private void ensureStudentHasNoConfirmedOffer(Long studentId) {
        if (!projectMemberRepository.findByStudentStudentId(studentId).isEmpty()) {
            throw new IllegalArgumentException("This student has already confirmed a project");
        }
    }

    private Student getStudentByAccount(Long accountId) {
        Account account = getAccount(accountId);
        if (account.getIdentity() != AccountIdentity.STUDENT || account.getStudent() == null) {
            throw new IllegalArgumentException("Current account is not a student");
        }
        return account.getStudent();
    }

    private Teacher getTeacherByAccount(Long accountId) {
        Account account = getAccount(accountId);
        if (account.getIdentity() != AccountIdentity.TEACHER || account.getTeacher() == null) {
            throw new IllegalArgumentException("Current account is not a teacher");
        }
        return account.getTeacher();
    }

    private Account getAccount(Long accountId) {
        return accountRepository.findById(accountId)
            .orElseThrow(() -> new IllegalArgumentException("Account not found"));
    }

    private Application getStudentOwnedApplication(Long studentId, Long applicationId) {
        return applicationRepository.findById(applicationId)
            .filter(application -> Objects.equals(application.getStudent().getStudentId(), studentId))
            .orElseThrow(() -> new IllegalArgumentException("Application not found"));
    }

    private Application getTeacherOwnedApplication(Long teacherId, Long applicationId) {
        return applicationRepository.findById(applicationId)
            .filter(application -> Objects.equals(application.getTeacher().getTeacherId(), teacherId))
            .orElseThrow(() -> new IllegalArgumentException("Application not found"));
    }
}
