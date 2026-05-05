package com.cpt202.backend.module5.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.BatchScheduleRequest;
import com.cpt202.backend.dto.flow.InterviewInviteRequest;
import com.cpt202.backend.dto.flow.OfferBatchRequest;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.ApplicationInterview;
import com.cpt202.backend.entity.ApplicationOffer;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ApplicationRound;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.module7.service.SecondRoundCollectionService;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationInterviewRepository;
import com.cpt202.backend.repository.ApplicationOfferRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.shared.service.OperationLogService;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TeacherApplicationDecisionService {

    private final AccountRepository accountRepository;
    private final ProjectRepository projectRepository;
    private final ApplicationRepository applicationRepository;
    private final ApplicationInterviewRepository applicationInterviewRepository;
    private final ApplicationOfferRepository applicationOfferRepository;
    private final OperationLogService operationLogService;
    private final SecondRoundCollectionService secondRoundCollectionService;

    public TeacherApplicationDecisionService(
        AccountRepository accountRepository,
        ProjectRepository projectRepository,
        ApplicationRepository applicationRepository,
        ApplicationInterviewRepository applicationInterviewRepository,
        ApplicationOfferRepository applicationOfferRepository,
        OperationLogService operationLogService,
        SecondRoundCollectionService secondRoundCollectionService
    ) {
        this.accountRepository = accountRepository;
        this.projectRepository = projectRepository;
        this.applicationRepository = applicationRepository;
        this.applicationInterviewRepository = applicationInterviewRepository;
        this.applicationOfferRepository = applicationOfferRepository;
        this.operationLogService = operationLogService;
        this.secondRoundCollectionService = secondRoundCollectionService;
    }

    @Transactional
    public Result<Void> inviteInterview(Long accountId, Long applicationId, InterviewInviteRequest request) {
        Teacher teacher = getTeacherByAccount(accountId);
        Application application = getTeacherOwnedApplication(teacher.getTeacherId(), applicationId);
        if (application.getApplicationRound() == ApplicationRound.SECOND_ROUND) {
            return Result.failure(400, "Second-round applications skip the interview stage");
        }
        String slotValidationMessage = validateInterviewSlotRequest(request.getSlots());
        if (slotValidationMessage != null) {
            return Result.failure(400, slotValidationMessage);
        }
        List<String> slots = sanitizeSlots(request.getSlots());
        String processingStateMessage = validateTeacherProcessingState(application, "be scheduled again");
        if (processingStateMessage != null) {
            return Result.failure(400, processingStateMessage);
        }

        application.setStatus(ApplicationStatus.PENDING);
        applicationRepository.save(application);
        ApplicationInterview interview = findOrCreateInterview(application);
        interview.setInterviewSlots(slots);
        interview.setSelectedInterviewSlot(null);
        interview.setInterviewAccepted(null);
        interview.setInterviewMode(null);
        interview.setInterviewLocationOrLink(null);
        interview.setInvitedAt(LocalDateTime.now());
        interview.setRespondedAt(null);
        applicationInterviewRepository.save(interview);
        logFlowEvent(accountId, "INTERVIEW_INVITED", application, application.getProject(), teacher.getName() + " sent an interview invitation", null, slots);
        return Result.success("Interview invitation sent", null);
    }

    @Transactional
    public Result<Void> batchScheduleInterviews(Long accountId, BatchScheduleRequest request, HttpServletRequest servletRequest) {
        Teacher teacher = getTeacherByAccount(accountId);
        List<Long> applicationIds = optionalList(request.applicationIds());
        if (applicationIds.isEmpty()) {
            return Result.failure(400, "At least one application must be selected");
        }
        String slotValidationMessage = validateInterviewSlotRequest(request.slots());
        if (slotValidationMessage != null) {
            return Result.failure(400, slotValidationMessage);
        }
        List<String> slots = sanitizeSlots(request.slots());
        String interviewMode = normalizeInterviewMode(request.mode());
        String interviewLocationOrLink = normalizeNullableText(request.locationOrLink());
        if ("online".equals(interviewMode) && isBlank(interviewLocationOrLink)) {
            return Result.failure(400, "Online interviews require a meeting link");
        }
        if ("offline".equals(interviewMode) && isBlank(interviewLocationOrLink)) {
            return Result.failure(400, "Offline interviews require a location");
        }

        for (Long applicationId : applicationIds) {
            Application application = getTeacherOwnedApplication(teacher.getTeacherId(), applicationId);
            if (application.getApplicationRound() == ApplicationRound.SECOND_ROUND) {
                continue;
            }
            String processingStateMessage = validateTeacherProcessingState(application, "be scheduled again");
            if (processingStateMessage != null) {
                return Result.failure(400, processingStateMessage);
            }

            application.setStatus(ApplicationStatus.PENDING);
            applicationRepository.save(application);
            ApplicationInterview interview = findOrCreateInterview(application);
            interview.setInterviewSlots(slots);
            interview.setSelectedInterviewSlot(null);
            interview.setInterviewAccepted(null);
            interview.setInterviewMode(interviewMode);
            interview.setInterviewLocationOrLink(interviewLocationOrLink);
            interview.setInvitedAt(LocalDateTime.now());
            interview.setRespondedAt(null);
            applicationInterviewRepository.save(interview);
            logFlowEvent(accountId, "INTERVIEW_INVITED", application, application.getProject(), teacher.getName() + " sent an interview invitation (Batch)", null, slots);
        }

        operationLogService.log(accountId, "INTERVIEW_BATCH_SCHEDULE", "Batch", "Issued interview invitations", true, servletRequest);
        return Result.success("Batch interview invitations sent", null);
    }

    @Transactional
    public Result<Void> issueOffers(Long accountId, OfferBatchRequest request, HttpServletRequest servletRequest) {
        Account account = getAccount(accountId);
        Project project = projectRepository.findById(request.getProjectCode())
            .orElseThrow(() -> new IllegalArgumentException("Project not found"));
        boolean teacherOwner = account.getTeacher() != null && Objects.equals(project.getTeacher().getTeacherId(), account.getTeacher().getTeacherId());
        if (!teacherOwner) {
            return Result.failure(403, "Only the project supervisor can decide applications");
        }

        List<Application> projectApplications = applicationRepository.findByProjectProjectCode(project.getProjectCode()).stream()
            .filter(this::isTeacherVisibleApplication)
            .toList();
        expireOverdueOffers(projectApplications);
        var applicationMap = projectApplications.stream()
            .collect(Collectors.toMap(Application::getApplicationId, application -> application));

        Set<Long> offerIds = new HashSet<>(optionalList(request.getOfferApplicationIds()));
        Set<Long> rejectIds = new HashSet<>(optionalList(request.getRejectApplicationIds()));
        if (!optionalList(request.getWaitlistApplicationIds()).isEmpty()) {
            return Result.failure(400, "Waiting list is not supported in the current workflow");
        }
        if (!isDisjoint(offerIds, Set.of(), rejectIds)) {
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

        for (Long applicationId : offerIds) {
            Application application = applicationMap.get(applicationId);
            if (application == null) {
                return Result.failure(400, "Offer application does not belong to this project");
            }
            String processingStateMessage = validateTeacherProcessingState(application, "receive another offer");
            if (processingStateMessage != null) {
                return Result.failure(400, processingStateMessage);
            }
            ApplicationInterview interview = findInterview(application);
            if (application.getApplicationRound() != ApplicationRound.SECOND_ROUND && !Boolean.TRUE.equals(interviewAccepted(interview))) {
                return Result.failure(400, "Only applicants who accepted an interview slot can receive an offer");
            }
            if (application.getApplicationRound() == ApplicationRound.SECOND_ROUND) {
                secondRoundCollectionService.acceptSecondRoundApplication(application);
                logFlowEvent(accountId, "OFFER_ISSUED", application, project, resolveActorName(account) + " directly accepted a second-round application", selectedInterviewSlot(interview), interviewSlots(interview));
            } else {
                application.setStatus(ApplicationStatus.PROVISIONAL_ACCEPTED);
                ApplicationOffer offer = findOrCreateOffer(application);
                LocalDateTime now = LocalDateTime.now();
                offer.setOfferedAt(now);
                offer.setOfferExpireAt(now.plusHours(48));
                offer.setRespondedAt(null);
                applicationOfferRepository.save(offer);
                logFlowEvent(accountId, "OFFER_ISSUED", application, project, resolveActorName(account) + " issued a provisional offer", selectedInterviewSlot(interview), interviewSlots(interview));
            }
        }

        for (Long applicationId : rejectIds) {
            Application application = applicationMap.get(applicationId);
            if (application == null) {
                return Result.failure(400, "Rejected application does not belong to this project");
            }
            String processingStateMessage = validateTeacherProcessingState(application, "be rejected now");
            if (processingStateMessage != null) {
                return Result.failure(400, processingStateMessage);
            }
            ApplicationInterview interview = findInterview(application);
            if (!interviewSlotsOrEmpty(interview).isEmpty() && interviewAccepted(interview) == null) {
                return Result.failure(400, "Please wait for the student to respond to the interview before making a decision");
            }
            application.setStatus(ApplicationStatus.REJECTED);
            logFlowEvent(accountId, "APPLICATION_REJECTED", application, project, resolveActorName(account) + " rejected the application", selectedInterviewSlot(interview), interviewSlots(interview));
        }

        applicationRepository.saveAll(projectApplications);
        operationLogService.log(accountId, "FLOW_DECISION_BATCH", project.getProjectCode(), "Saved teacher offer decisions", true, servletRequest);
        return Result.success("Offer decisions saved", null);
    }

    private Account getAccount(Long accountId) {
        return accountRepository.findById(accountId).orElseThrow(() -> new IllegalArgumentException("Account not found"));
    }

    private Teacher getTeacherByAccount(Long accountId) {
        Account account = getAccount(accountId);
        if (account.getIdentity() != AccountIdentity.TEACHER || account.getTeacher() == null) {
            throw new IllegalArgumentException("Teacher account required");
        }
        return account.getTeacher();
    }

    private Application getTeacherOwnedApplication(Long teacherId, Long applicationId) {
        return applicationRepository.findById(applicationId)
            .filter(application -> Objects.equals(application.getTeacher().getTeacherId(), teacherId))
            .filter(this::isTeacherVisibleApplication)
            .orElseThrow(() -> new IllegalArgumentException("Application not found"));
    }

    private void expireOverdueOffers(List<Application> applications) {
        LocalDateTime now = LocalDateTime.now();
        List<Application> expiredApplications = applications.stream()
            .filter(application -> application.getStatus() == ApplicationStatus.PROVISIONAL_ACCEPTED)
            .filter(application -> {
                ApplicationOffer offer = findOffer(application);
                return offerExpireAt(offer) != null && offerExpireAt(offer).isBefore(now);
            })
            .toList();
        if (expiredApplications.isEmpty()) {
            return;
        }

        for (Application application : expiredApplications) {
            application.setStatus(ApplicationStatus.REJECTED);
        }
        applicationRepository.saveAll(expiredApplications);
        applicationOfferRepository.deleteAll(applicationOfferRepository.findAllById(expiredApplications.stream()
            .map(Application::getApplicationId)
            .toList()));
    }

    private ApplicationInterview findInterview(Application application) {
        if (application == null || application.getApplicationId() == null) {
            return null;
        }
        return applicationInterviewRepository.findById(application.getApplicationId()).orElse(null);
    }

    private ApplicationOffer findOffer(Application application) {
        if (application == null || application.getApplicationId() == null) {
            return null;
        }
        return applicationOfferRepository.findById(application.getApplicationId()).orElse(null);
    }

    private ApplicationOffer findOrCreateOffer(Application application) {
        return applicationOfferRepository.findById(application.getApplicationId())
            .orElseGet(() -> ApplicationOffer.builder()
                .application(application)
                .build());
    }

    private ApplicationInterview findOrCreateInterview(Application application) {
        return applicationInterviewRepository.findById(application.getApplicationId())
            .orElseGet(() -> ApplicationInterview.builder()
                .application(application)
                .build());
    }

    private List<String> interviewSlots(ApplicationInterview interview) {
        return interview == null ? null : interview.getInterviewSlots();
    }

    private List<String> interviewSlotsOrEmpty(ApplicationInterview interview) {
        List<String> slots = interviewSlots(interview);
        return slots == null ? List.of() : slots;
    }

    private String selectedInterviewSlot(ApplicationInterview interview) {
        return interview == null ? null : interview.getSelectedInterviewSlot();
    }

    private Boolean interviewAccepted(ApplicationInterview interview) {
        return interview == null ? null : interview.getInterviewAccepted();
    }

    private LocalDateTime offerExpireAt(ApplicationOffer offer) {
        return offer == null ? null : offer.getOfferExpireAt();
    }

    private boolean isActiveOffer(Application application) {
        return application.getStatus() == ApplicationStatus.PROVISIONAL_ACCEPTED || application.getStatus() == ApplicationStatus.ACCEPTED;
    }

    private boolean isTeacherVisibleApplication(Application application) {
        return application.getStatus() != ApplicationStatus.WITHDRAWN;
    }

    private String validateTeacherProcessingState(Application application, String actionDescription) {
        if (application == null || application.getStatus() == null) {
            return "Application not found";
        }
        return switch (application.getStatus()) {
            case PENDING -> null;
            case PROVISIONAL_ACCEPTED -> "This application is waiting for the student's offer response and cannot " + actionDescription;
            case ACCEPTED -> "Accepted applications cannot " + actionDescription;
            case REJECTED, WITHDRAWN -> "Closed applications cannot " + actionDescription;
        };
    }

    private int calculateOfferLimit(Integer capacity) {
        return (int) Math.floor((capacity == null ? 0 : capacity) * 1.2d);
    }

    private String normalizeInterviewMode(String mode) {
        if (isBlank(mode)) {
            return "online";
        }
        String normalized = mode.trim().toLowerCase(Locale.ROOT);
        if (!Set.of("online", "offline").contains(normalized)) {
            throw new IllegalArgumentException("Interview mode must be online or offline");
        }
        return normalized;
    }

    private String normalizeNullableText(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }

    private String resolveActorName(Account account) {
        if (account == null) {
            return "System";
        }
        if (account.getTeacher() != null && !isBlank(account.getTeacher().getName())) {
            return account.getTeacher().getName();
        }
        if (account.getStudent() != null && !isBlank(account.getStudent().getName())) {
            return account.getStudent().getName();
        }
        return account.getUsername();
    }

    private void logFlowEvent(
        Long actorAccountId,
        String actionType,
        Application application,
        Project project,
        String description,
        String selectedSlot,
        List<String> interviewSlots
    ) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("applicationId", application.getApplicationId());
        metadata.put("projectCode", project.getProjectCode());
        metadata.put("projectTitle", project.getTitle());
        metadata.put("teacherId", application.getTeacher().getTeacherId());
        metadata.put("teacherName", application.getTeacher().getName());
        metadata.put("studentId", application.getStudent().getStudentId());
        metadata.put("studentName", application.getStudent().getName());
        metadata.put("selectedSlot", selectedSlot);
        metadata.put("interviewSlots", interviewSlots);
        operationLogService.log(actorAccountId, actionType, String.valueOf(application.getApplicationId()), description, true, null, metadata);
    }

    private <T> List<T> optionalList(List<T> values) {
        return values == null ? List.of() : values;
    }

    private List<String> normalizeSlots(List<String> slots) {
        return optionalList(slots).stream()
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(value -> !value.isBlank())
            .map(value -> value.replace('T', ' '))
            .toList();
    }

    private List<String> sanitizeSlots(List<String> slots) {
        return normalizeSlots(slots).stream()
            .distinct()
            .sorted()
            .toList();
    }

    private String validateInterviewSlotRequest(List<String> slots) {
        List<String> normalizedSlots = normalizeSlots(slots);
        if (normalizedSlots.size() != new HashSet<>(normalizedSlots).size()) {
            return "Duplicate interview slots are not allowed";
        }
        if (normalizedSlots.size() > 5) {
            return "No more than 5 candidate interview slots are allowed";
        }
        if (normalizedSlots.size() < 2) {
            return "At least two candidate interview slots are required";
        }
        return null;
    }

    private boolean isDisjoint(Set<Long> first, Set<Long> second, Set<Long> third) {
        Set<Long> merged = new HashSet<>();
        merged.addAll(first);
        merged.addAll(second);
        merged.addAll(third);
        return merged.size() == first.size() + second.size() + third.size();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
