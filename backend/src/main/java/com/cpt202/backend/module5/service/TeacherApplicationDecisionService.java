package com.cpt202.backend.module5.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.OfferBatchRequest;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.module7.service.SecondRoundCollectionService;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.service.OperationLogService;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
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
    private final OperationLogService operationLogService;
    private final SecondRoundCollectionService secondRoundCollectionService;

    public TeacherApplicationDecisionService(
        AccountRepository accountRepository,
        ProjectRepository projectRepository,
        ApplicationRepository applicationRepository,
        OperationLogService operationLogService,
        SecondRoundCollectionService secondRoundCollectionService
    ) {
        this.accountRepository = accountRepository;
        this.projectRepository = projectRepository;
        this.applicationRepository = applicationRepository;
        this.operationLogService = operationLogService;
        this.secondRoundCollectionService = secondRoundCollectionService;
    }

    @Transactional
    public Result<Void> issueOffers(Long accountId, OfferBatchRequest request, HttpServletRequest servletRequest) {
        Account account = getAccount(accountId);
        Project project = projectRepository.findById(request.getProjectCode())
            .orElseThrow(() -> new IllegalArgumentException("Project not found"));
        boolean teacherOwner = account.getTeacher() != null && Objects.equals(project.getTeacher().getTeacherId(), account.getTeacher().getTeacherId());
        boolean delegatedReviewer = Objects.equals(project.getDelegatedReviewerAccountId(), accountId);
        if (!teacherOwner && !delegatedReviewer) {
            return Result.failure(403, "You can only manage your own delegated second-round projects");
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
            if (!Boolean.TRUE.equals(application.getSecondRoundApplication()) && !Boolean.TRUE.equals(application.getInterviewAccepted())) {
                return Result.failure(400, "Only applicants who accepted an interview slot can receive an offer");
            }
            if (Boolean.TRUE.equals(application.getSecondRoundApplication())) {
                secondRoundCollectionService.acceptSecondRoundApplication(application);
                logFlowEvent(accountId, "OFFER_ISSUED", application, project, resolveActorName(account) + " directly accepted a second-round application", application.getSelectedInterviewSlot(), null);
            } else {
                application.setStatus(ApplicationStatus.PROVISIONAL_ACCEPTED);
                application.setWaitingRank(null);
                application.setOfferExpireAt(LocalDateTime.now().plusHours(48));
                logFlowEvent(accountId, "OFFER_ISSUED", application, project, resolveActorName(account) + " issued a provisional offer", application.getSelectedInterviewSlot(), null);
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
            if (application.getInterviewSlots() != null && !application.getInterviewSlots().isEmpty() && application.getInterviewAccepted() == null) {
                return Result.failure(400, "Please wait for the student to respond to the interview before making a decision");
            }
            application.setStatus(ApplicationStatus.REJECTED);
            application.setWaitingRank(null);
            application.setOfferExpireAt(null);
            logFlowEvent(accountId, "APPLICATION_REJECTED", application, project, resolveActorName(account) + " rejected the application", application.getSelectedInterviewSlot(), null);
        }

        applicationRepository.saveAll(projectApplications);
        operationLogService.log(accountId, "FLOW_DECISION_BATCH", project.getProjectCode(), "Saved teacher offer decisions", true, servletRequest);
        return Result.success("Offer decisions saved", null);
    }

    private Account getAccount(Long accountId) {
        return accountRepository.findById(accountId).orElseThrow(() -> new IllegalArgumentException("Account not found"));
    }

    private void expireOverdueOffers(List<Application> applications) {
        LocalDateTime now = LocalDateTime.now();
        List<Application> expiredApplications = applications.stream()
            .filter(application -> application.getStatus() == ApplicationStatus.PROVISIONAL_ACCEPTED)
            .filter(application -> application.getOfferExpireAt() != null && application.getOfferExpireAt().isBefore(now))
            .toList();
        if (expiredApplications.isEmpty()) {
            return;
        }

        for (Application application : expiredApplications) {
            application.setStatus(ApplicationStatus.REJECTED);
            application.setOfferExpireAt(null);
            application.setWaitingRank(null);
        }
        applicationRepository.saveAll(expiredApplications);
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
        metadata.put("interviewSlots", interviewSlots == null ? application.getInterviewSlots() : interviewSlots);
        operationLogService.log(actorAccountId, actionType, String.valueOf(application.getApplicationId()), description, true, null, metadata);
    }

    private <T> List<T> optionalList(List<T> values) {
        return values == null ? List.of() : values;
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
