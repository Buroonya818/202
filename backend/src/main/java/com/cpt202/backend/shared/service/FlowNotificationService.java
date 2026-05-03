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
        String teacherName = stringify(metadata.get("teacherName"));
        String slot = stringify(metadata.get("selectedSlot"));
        String actionTime = formatTimelineTime(log.getCreatedAt());
        String title;
        String message;
        switch (category) {
            case "APPLICATION_SUBMITTED" -> {
                title = "申请已提交";
                message = "你于 " + actionTime + " 提交了项目“" + projectTitle + "”的申请";
            }
            case "APPLICATION_WITHDRAWN" -> {
                title = "申请已撤回";
                message = "你于 " + actionTime + " 撤回了项目“" + projectTitle + "”的申请";
            }
            case "INTERVIEW_INVITED" -> {
                title = "面试邀请";
                message = teacherName + " 于 " + actionTime + " 为项目“" + projectTitle + "”发出了面试邀请" + buildSlotSuffix(metadata, slot);
            }
            case "INTERVIEW_ACCEPTED" -> {
                title = "已确认面试";
                message = "你已于 " + actionTime + " 确认项目“" + projectTitle + "”的面试" + (isBlank(slot) ? "" : "，时间：" + slot);
            }
            case "INTERVIEW_DECLINED" -> {
                title = "已拒绝面试";
                message = "你已于 " + actionTime + " 拒绝项目“" + projectTitle + "”的面试邀请";
            }
            case "OFFER_ISSUED" -> {
                title = "收到录取";
                message = teacherName + " 于 " + actionTime + " 向你发出项目“" + projectTitle + "”的录取通知";
            }
            case "APPLICATION_REJECTED" -> {
                title = "申请被拒绝";
                message = teacherName + " 于 " + actionTime + " 拒绝了你对项目“" + projectTitle + "”的申请";
            }
            case "OFFER_ACCEPTED" -> {
                title = "已接受录取";
                message = "你已于 " + actionTime + " 接受项目“" + projectTitle + "”的录取";
            }
            case "OFFER_REJECTED" -> {
                title = "已放弃录取";
                message = "你已于 " + actionTime + " 放弃项目“" + projectTitle + "”的录取";
            }
            case "PROJECT_TERMINATION_REQUESTED" -> {
                title = "退组申请已提交";
                message = "你于 " + actionTime + " 提交了项目“" + projectTitle + "”的退出申请，等待导师处理";
            }
            case "PROJECT_TERMINATION_APPROVED" -> {
                title = "退出申请已通过";
                message = teacherName + " 于 " + actionTime + " 同意了你退出项目“" + projectTitle + "”";
            }
            case "PROJECT_TERMINATION_REJECTED" -> {
                title = "退出申请被驳回";
                message = teacherName + " 于 " + actionTime + " 驳回了你退出项目“" + projectTitle + "”的申请";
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
        String studentName = stringify(metadata.get("studentName"));
        String slot = stringify(metadata.get("selectedSlot"));
        String actionTime = formatTimelineTime(log.getCreatedAt());
        String title;
        String message;
        switch (category) {
            case "APPLICATION_SUBMITTED" -> {
                title = "收到新申请";
                message = studentName + " 于 " + actionTime + " 向项目“" + projectTitle + "”提交了申请";
            }
            case "APPLICATION_WITHDRAWN" -> {
                title = "学生撤回申请";
                message = studentName + " 于 " + actionTime + " 撤回了项目“" + projectTitle + "”的申请";
            }
            case "PROJECT_TERMINATION_REQUESTED" -> {
                title = "收到退出申请";
                message = studentName + " 于 " + actionTime + " 申请退出项目“" + projectTitle + "”，请在 Workspace 中处理";
            }
            case "INTERVIEW_ACCEPTED" -> {
                title = "学生接受面试";
                message = studentName + " 于 " + actionTime + " 接受了项目“" + projectTitle + "”的面试" + (isBlank(slot) ? "" : "，时间：" + slot);
            }
            case "INTERVIEW_DECLINED" -> {
                title = "学生拒绝面试";
                message = studentName + " 于 " + actionTime + " 拒绝了项目“" + projectTitle + "”的面试邀请";
            }
            case "OFFER_ACCEPTED" -> {
                title = "学生接受录取";
                message = studentName + " 于 " + actionTime + " 接受了项目“" + projectTitle + "”的录取";
            }
            case "OFFER_REJECTED" -> {
                title = "学生放弃录取";
                message = studentName + " 于 " + actionTime + " 放弃了项目“" + projectTitle + "”的录取";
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
            return "，时间：" + selectedSlot;
        }
        Object interviewSlots = metadata.get("interviewSlots");
        if (interviewSlots instanceof List<?> slots && !slots.isEmpty()) {
            return "，候选时间：" + slots.stream().map(String::valueOf).collect(Collectors.joining(" / "));
        }
        return "";
    }

    private String formatTimelineTime(LocalDateTime createdAt) {
        if (createdAt == null) {
            return "未知时间";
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
