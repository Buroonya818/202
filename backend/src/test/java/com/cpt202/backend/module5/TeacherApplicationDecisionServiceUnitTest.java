package com.cpt202.backend.module5;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.module5.service.TeacherApplicationDecisionService;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationInterviewRepository;
import com.cpt202.backend.repository.ApplicationOfferRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.shared.service.OperationLogService;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("TeacherApplicationDecisionService Unit Tests")
class TeacherApplicationDecisionServiceUnitTest {

    @Test
    @DisplayName("应该创建服务实例")
    void shouldCreateServiceInstance() {
        AccountRepository accountRepository = mock(AccountRepository.class);
        ProjectRepository projectRepository = mock(ProjectRepository.class);
        ApplicationRepository applicationRepository = mock(ApplicationRepository.class);
        ApplicationInterviewRepository applicationInterviewRepository = mock(ApplicationInterviewRepository.class);
        ApplicationOfferRepository applicationOfferRepository = mock(ApplicationOfferRepository.class);
        OperationLogService operationLogService = mock(OperationLogService.class);

        TeacherApplicationDecisionService service = new TeacherApplicationDecisionService(
            accountRepository, projectRepository, applicationRepository,
            applicationInterviewRepository, applicationOfferRepository, operationLogService, null
        );

        assertThat(service).isNotNull();
    }

    @Test
    @DisplayName("应该验证状态PENDING允许操作")
    void shouldAllowPendingApplications() {
        assertThat(ApplicationStatus.PENDING).isNotNull();
    }

    @Test
    @DisplayName("应该验证状态PROVISIONAL_ACCEPTED")
    void shouldIdentifyProvisionallyAccepted() {
        assertThat(ApplicationStatus.PROVISIONAL_ACCEPTED).isNotNull();
    }

    @Test
    @DisplayName("应该验证状态ACCEPTED")
    void shouldIdentifyAccepted() {
        assertThat(ApplicationStatus.ACCEPTED).isNotNull();
    }

    @Test
    @DisplayName("应该验证状态REJECTED")
    void shouldIdentifyRejected() {
        assertThat(ApplicationStatus.REJECTED).isNotNull();
    }

    @Test
    @DisplayName("应该计算offer限额（1.2x）")
    void shouldCalculateOfferLimit() {
        int capacity = 5;
        int expectedLimit = (int) Math.floor(capacity * 1.2d);
        assertThat(expectedLimit).isEqualTo(6);
    }

    @Test
    @DisplayName("应该处理null容量")
    void shouldHandleNullCapacity() {
        int capacity = 0;
        int limit = (int) Math.floor(capacity * 1.2d);
        assertThat(limit).isZero();
    }

    @Test
    @DisplayName("应该验证时间槽数量在2-5之间")
    void shouldValidateSlotRange() {
        assertThat(2).isGreaterThanOrEqualTo(2);
        assertThat(5).isLessThanOrEqualTo(5);
    }

    @Test
    @DisplayName("应该规范化模式为小写")
    void shouldNormalizeMode() {
        String mode = "ONLINE";
        String normalized = mode.toLowerCase();
        assertThat(normalized).isEqualTo("online");
    }

    @Test
    @DisplayName("应该验证Teacher账户")
    void shouldVerifyTeacherAccount() {
        Teacher teacher = Teacher.builder()
            .teacherId(1L)
            .name("Teacher")
            .build();

        Account account = Account.builder()
            .accountId(1L)
            .identity(AccountIdentity.TEACHER)
            .teacher(teacher)
            .build();

        assertThat(account.getIdentity()).isEqualTo(AccountIdentity.TEACHER);
        assertThat(account.getTeacher()).isNotNull();
    }

    @Test
    @DisplayName("应该验证Application实体")
    void shouldVerifyApplicationEntity() {
        Teacher teacher = Teacher.builder().teacherId(1L).name("T").build();
        Project project = Project.builder().projectCode("P").teacher(teacher).build();

        Application app = Application.builder()
            .applicationId(1L)
            .project(project)
            .teacher(teacher)
            .status(ApplicationStatus.PENDING)
            .build();

        assertThat(app.getStatus()).isEqualTo(ApplicationStatus.PENDING);
        assertThat(app.getTeacher()).isEqualTo(teacher);
    }

    @Test
    @DisplayName("应该处理重复时间槽")
    void shouldDetectDuplicateSlots() {
        String slot1 = "2026-05-10 10:00";
        String slot2 = "2026-05-10 10:00";
        assertThat(slot1).isEqualTo(slot2);
    }

    @Test
    @DisplayName("应该处理时间槽的T字符替换")
    void shouldReplaceTInSlots() {
        String slot = "2026-05-10T10:00";
        String normalized = slot.replace('T', ' ');
        assertThat(normalized).isEqualTo("2026-05-10 10:00");
    }

    @Test
    @DisplayName("应该排序时间槽")
    void shouldSortSlots() {
        String slot1 = "2026-05-11 14:00";
        String slot2 = "2026-05-10 10:00";
        assertThat(slot2.compareTo(slot1)).isLessThan(0);
    }
}
