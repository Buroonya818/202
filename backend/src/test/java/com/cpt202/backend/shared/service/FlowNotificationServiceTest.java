package com.cpt202.backend.shared.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.FlowNotificationResponse;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.OperationLog;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.OperationLogRepository;
import com.cpt202.backend.repository.ProjectRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FlowNotificationServiceTest {

    @Test
    void studentApplicationSubmittedNotificationIsRenderedInEnglish() {
        AccountRepository accountRepository = mock(AccountRepository.class);
        ApplicationRepository applicationRepository = mock(ApplicationRepository.class);
        OperationLogRepository operationLogRepository = mock(OperationLogRepository.class);
        ProjectRepository projectRepository = mock(ProjectRepository.class);
        FlowNotificationService service = new FlowNotificationService(
            accountRepository,
            applicationRepository,
            operationLogRepository,
            projectRepository
        );

        Student student = Student.builder()
            .studentId(11L)
            .name("Alex Student")
            .department("Computer Science")
            .build();
        Account account = Account.builder()
            .accountId(101L)
            .username("alex")
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .build();
        Teacher teacher = Teacher.builder()
            .teacherId(21L)
            .name("Dr Smith")
            .department("Computer Science")
            .build();
        Project project = Project.builder()
            .projectCode("PROJ-TEST")
            .title("Lightweight Visual Defect Detection for Intelligent Manufacturing")
            .teacher(teacher)
            .capacity(3)
            .build();
        Application application = Application.builder()
            .applicationId(501L)
            .status(ApplicationStatus.PENDING)
            .student(student)
            .teacher(teacher)
            .project(project)
            .build();
        OperationLog log = OperationLog.builder()
            .logId(9001L)
            .actionType("APPLICATION_SUBMITTED")
            .createdAt(LocalDateTime.of(2026, 5, 5, 20, 2))
            .metadata(Map.of(
                "studentId", 11L,
                "applicationId", 501L,
                "projectCode", "PROJ-TEST",
                "projectTitle", project.getTitle(),
                "teacherName", "Dr Smith",
                "studentName", "Alex Student"
            ))
            .build();

        when(accountRepository.findById(101L)).thenReturn(Optional.of(account));
        when(applicationRepository.findByStudentStudentId(11L)).thenReturn(List.of(application));
        when(operationLogRepository.findTop300ByOrderByCreatedAtDesc()).thenReturn(List.of(log));

        Result<FlowNotificationResponse> result = service.getStudentNotifications(101L);

        assertThat(result.getData().items()).hasSize(1);
        FlowNotificationResponse.NotificationItem item = result.getData().items().get(0);
        assertThat(item.title()).isEqualTo("Application Submitted");
        assertThat(item.message())
            .isEqualTo("You submitted an application for \"Lightweight Visual Defect Detection for Intelligent Manufacturing\" at 2026-05-05 20:02.");
    }
}
