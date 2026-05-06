package com.cpt202.backend.shared.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.FlowNotificationResponse;
import com.cpt202.backend.dto.flow.StudentDashboardResponse;
import com.cpt202.backend.dto.flow.StudentMessagesResponse;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.OperationLog;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.OperationLogRepository;
import com.cpt202.backend.repository.ProjectRepository;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FlowNotificationService {

    private final AccountRepository accountRepository;
    private final ApplicationRepository applicationRepository;
    private final OperationLogRepository operationLogRepository;
    private final ProjectRepository projectRepository;

    public FlowNotificationService(
        AccountRepository accountRepository,
        ApplicationRepository applicationRepository,
        OperationLogRepository operationLogRepository,
        ProjectRepository projectRepository
    ) {
        this.accountRepository = accountRepository;
        this.applicationRepository = applicationRepository;
        this.operationLogRepository = operationLogRepository;
        this.projectRepository = projectRepository;
    }

    @Transactional(readOnly = true)
    public Result<FlowNotificationResponse> getStudentNotifications(Long accountId) {
        Student student = getStudentByAccount(accountId);
        List<Application> applications = applicationRepository.findByStudentStudentId(student.getStudentId());
        Map<Long, Application> applicationById = applications.stream()
            .collect(Collectors.toMap(Application::getApplicationId, value -> value));
        List<FlowNotificationResponse.NotificationItem> items = buildStudentTimelineItems(applicationById, student.getStudentId());
        return Result.success("Student notifications fetched", FlowNotificationResponse.builder().items(items).build());
    }

    @Transactional(readOnly = true)
    public Result<FlowNotificationResponse> getTeacherNotifications(Long accountId) {
        Teacher teacher = getTeacherByAccount(accountId);
        Set<String> ownedProjects = projectRepository.findByTeacherTeacherId(teacher.getTeacherId()).stream()
            .map(project -> project.getProjectCode())
            .collect(Collectors.toSet());
        Map<Long, Application> applicationById = applicationRepository.findByTeacherTeacherId(teacher.getTeacherId()).stream()
            .collect(Collectors.toMap(Application::getApplicationId, value -> value));
        List<FlowNotificationResponse.NotificationItem> items = operationLogRepository.findTop300ByOrderByCreatedAtDesc().stream()
            .map(log -> toTeacherNotification(log, applicationById, ownedProjects))
            .filter(Objects::nonNull)
            .sorted(Comparator.comparing(FlowNotificationResponse.NotificationItem::createdAt).reversed())
            .toList();
        return Result.success("Teacher notifications fetched", FlowNotificationResponse.builder().items(items).build());
    }

    @Transactional(readOnly = true)
    public Result<StudentMessagesResponse> getStudentMessages(Long accountId) {
        Student student = getStudentByAccount(accountId);
        List<Application> applications = applicationRepository.findByStudentStudentId(student.getStudentId());
        Map<Long, Application> applicationById = applications.stream()
            .collect(Collectors.toMap(Application::getApplicationId, value -> value));
        StudentMessagesResponse response = StudentMessagesResponse.builder()
            .messages(buildStudentDashboardMessages(applicationById, student.getStudentId()))
            .build();
        return Result.success("Student messages fetched", response);
    }

    @Transactional(readOnly = true)
    public List<StudentDashboardResponse.DashboardMessage> buildStudentDashboardMessages(
        Map<Long, Application> applications,
        Long currentStudentId
    ) {
        return buildStudentMessages(buildStudentTimelineItems(applications, currentStudentId));
    }

    private List<StudentDashboardResponse.DashboardMessage> buildStudentMessages(List<FlowNotificationResponse.NotificationItem> items) {
        return items.stream()
            .limit(5)
            .map(item -> StudentDashboardResponse.DashboardMessage.builder()
                .id(item.id())
                .category(item.category())
                .title(item.title())
                .content(item.message())
                .projectCode(item.projectCode())
                .applicationId(item.applicationId())
                .createdAt(item.createdAt())
                .build())
            .toList();
    }

    private List<FlowNotificationResponse.NotificationItem> buildStudentTimelineItems(
        Map<Long, Application> applications,
        Long currentStudentId
    ) {
        return operationLogRepository.findTop300ByOrderByCreatedAtDesc().stream()
            .map(log -> toStudentNotification(log, applications, currentStudentId))
            .filter(Objects::nonNull)
            .sorted(Comparator.comparing(FlowNotificationResponse.NotificationItem::createdAt).reversed())
            .toList();
    }

    private FlowNotificationResponse.NotificationItem toStudentNotification(
        OperationLog log,
        Map<Long, Application> applications,
        Long currentStudentId
    ) {
        Map<String, Object> metadata = log.getMetadata();
        if (metadata == null) {
            return null;
        }
        Long studentId = toLong(metadata.get("studentId"));
        if (!Objects.equals(studentId, currentStudentId)) {
            return null;
        }
        Long applicationId = toLong(metadata.get("applicationId"));
        Application application = applicationId == null ? null : applications.get(applicationId);
        String category = String.valueOf(log.getActionType());
        if (isTerminationCategory(category) && applicationId == null) {
            return null;
        }
        String projectTitle = valueOr(application == null ? null : application.getProject().getTitle(), metadata.get("projectTitle"));
        String projectCode = valueOr(application == null ? null : application.getProject().getProjectCode(), metadata.get("projectCode"));
        String projectLabel = projectLabel(projectTitle, projectCode);
        String teacherName = valueOr(stringify(metadata.get("teacherName")), "your teacher");
        String slot = stringify(metadata.get("selectedSlot"));
        String actionTime = formatTimelineTime(log.getCreatedAt());
        String title;
        String message;
        switch (category) {
            case "APPLICATION_SUBMITTED" -> {
                title = "Application Submitted";
                message = "You submitted an application for " + projectLabel + " at " + actionTime + ".";
            }
            case "APPLICATION_WITHDRAWN" -> {
                title = "Application Withdrawn";
                message = "You withdrew your application for " + projectLabel + " at " + actionTime + ".";
            }
            case "INTERVIEW_INVITED" -> {
                title = "Interview Invitation";
                message = teacherName + " invited you to interview for " + projectLabel + " at " + actionTime + buildSlotSuffix(metadata, slot) + ".";
            }
            case "INTERVIEW_ACCEPTED" -> {
                title = "Interview Confirmed";
                message = "You confirmed the interview for " + projectLabel + " at " + actionTime + selectedSlotSuffix(slot) + ".";
            }
            case "INTERVIEW_DECLINED" -> {
                title = "Interview Declined";
                message = "You declined the interview invitation for " + projectLabel + " at " + actionTime + ".";
            }
            case "OFFER_ISSUED" -> {
                title = "Offer Received";
                message = teacherName + " sent you an offer for " + projectLabel + " at " + actionTime + ".";
            }
            case "APPLICATION_REJECTED" -> {
                title = "Application Rejected";
                message = teacherName + " rejected your application for " + projectLabel + " at " + actionTime + ".";
            }
            case "OFFER_ACCEPTED" -> {
                title = "Offer Accepted";
                message = "You accepted the offer for " + projectLabel + " at " + actionTime + ".";
            }
            case "OFFER_REJECTED" -> {
                title = "Offer Declined";
                message = "You declined the offer for " + projectLabel + " at " + actionTime + ".";
            }
            case "PROJECT_TERMINATION_REQUESTED" -> {
                title = "Exit Request Submitted";
                message = "You requested to leave " + projectLabel + " at " + actionTime + ". Waiting for supervisor review.";
            }
            case "PROJECT_TERMINATION_APPROVED" -> {
                title = "Exit Request Approved";
                message = teacherName + " approved your request to leave " + projectLabel + " at " + actionTime + ".";
            }
            case "PROJECT_TERMINATION_REJECTED" -> {
                title = "Exit Request Rejected";
                message = teacherName + " rejected your request to leave " + projectLabel + " at " + actionTime + ".";
            }
            default -> {
                return null;
            }
        }
        return FlowNotificationResponse.NotificationItem.builder()
            .id(String.valueOf(log.getLogId()))
            .category(category)
            .title(title)
            .message(message)
            .projectCode(projectCode)
            .projectTitle(projectTitle)
            .applicationId(applicationId)
            .createdAt(log.getCreatedAt())
            .build();
    }

    private FlowNotificationResponse.NotificationItem toTeacherNotification(
        OperationLog log,
        Map<Long, Application> applications,
        Set<String> ownedProjects
    ) {
        Map<String, Object> metadata = log.getMetadata();
        if (metadata == null) {
            return null;
        }
        String projectCode = stringify(metadata.get("projectCode"));
        if (isBlank(projectCode) || !ownedProjects.contains(projectCode)) {
            return null;
        }
        Long applicationId = toLong(metadata.get("applicationId"));
        Application application = applicationId == null ? null : applications.get(applicationId);
        String category = String.valueOf(log.getActionType());
        if (isTerminationCategory(category) && applicationId == null) {
            return null;
        }
        if (application != null && !isTeacherVisibleApplication(application)) {
            return null;
        }
        String projectTitle = stringify(metadata.get("projectTitle"));
        String projectLabel = projectLabel(projectTitle, projectCode);
        String studentName = valueOr(stringify(metadata.get("studentName")), "A student");
        String slot = stringify(metadata.get("selectedSlot"));
        String actionTime = formatTimelineTime(log.getCreatedAt());
        String title;
        String message;
        switch (category) {
            case "APPLICATION_SUBMITTED" -> {
                title = "New Application";
                message = studentName + " submitted an application for " + projectLabel + " at " + actionTime + ".";
            }
            case "APPLICATION_WITHDRAWN" -> {
                title = "Application Withdrawn";
                message = studentName + " withdrew the application for " + projectLabel + " at " + actionTime + ".";
            }
            case "PROJECT_TERMINATION_REQUESTED" -> {
                title = "Exit Request Received";
                message = studentName + " requested to leave " + projectLabel + " at " + actionTime + ". Please review it in Workspace.";
            }
            case "INTERVIEW_ACCEPTED" -> {
                title = "Interview Accepted";
                message = studentName + " accepted the interview for " + projectLabel + " at " + actionTime + selectedSlotSuffix(slot) + ".";
            }
            case "INTERVIEW_DECLINED" -> {
                title = "Interview Declined";
                message = studentName + " declined the interview invitation for " + projectLabel + " at " + actionTime + ".";
            }
            case "OFFER_ACCEPTED" -> {
                title = "Offer Accepted";
                message = studentName + " accepted the offer for " + projectLabel + " at " + actionTime + ".";
            }
            case "OFFER_REJECTED" -> {
                title = "Offer Declined";
                message = studentName + " declined the offer for " + projectLabel + " at " + actionTime + ".";
            }
            default -> {
                return null;
            }
        }
        return FlowNotificationResponse.NotificationItem.builder()
            .id(String.valueOf(log.getLogId()))
            .category(category)
            .title(title)
            .message(message)
            .projectCode(projectCode)
            .projectTitle(projectTitle)
            .applicationId(applicationId)
            .createdAt(log.getCreatedAt())
            .build();
    }

    private boolean isTeacherVisibleApplication(Application application) {
        return application.getStatus() != ApplicationStatus.WITHDRAWN;
    }

    private boolean isTerminationCategory(String category) {
        return category != null && category.startsWith("PROJECT_TERMINATION");
    }

    private String buildSlotSuffix(Map<String, Object> metadata, String selectedSlot) {
        if (!isBlank(selectedSlot)) {
            return " for " + selectedSlot;
        }
        Object interviewSlots = metadata.get("interviewSlots");
        if (interviewSlots instanceof List<?> slots && !slots.isEmpty()) {
            return " with candidate slots: " + slots.stream().map(String::valueOf).collect(Collectors.joining(" / "));
        }
        return "";
    }

    private String selectedSlotSuffix(String selectedSlot) {
        return isBlank(selectedSlot) ? "" : " for " + selectedSlot;
    }

    private String projectLabel(String projectTitle, String projectCode) {
        String label = valueOr(projectTitle, projectCode);
        return isBlank(label) ? "this project" : "\"" + label + "\"";
    }

    private String formatTimelineTime(LocalDateTime createdAt) {
        if (createdAt == null) {
            return "an unknown time";
        }
        return createdAt.toLocalDate() + " " + createdAt.toLocalTime().withSecond(0).withNano(0);
    }

    private String valueOr(String primary, Object fallback) {
        return !isBlank(primary) ? primary : stringify(fallback);
    }

    private String stringify(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private Long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return Long.parseLong(text);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private Account getAccount(Long accountId) {
        return accountRepository.findById(accountId).orElseThrow(() -> new IllegalArgumentException("Account not found"));
    }

    private Student getStudentByAccount(Long accountId) {
        Account account = getAccount(accountId);
        if (account.getIdentity() != AccountIdentity.STUDENT || account.getStudent() == null) {
            throw new IllegalArgumentException("Student account required");
        }
        return account.getStudent();
    }

    private Teacher getTeacherByAccount(Long accountId) {
        Account account = getAccount(accountId);
        if (account.getIdentity() != AccountIdentity.TEACHER || account.getTeacher() == null) {
            throw new IllegalArgumentException("Teacher account required");
        }
        return account.getTeacher();
    }
}
