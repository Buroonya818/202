package com.cpt202.backend.module6;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.BatchScheduleRequest;
import com.cpt202.backend.dto.flow.InterviewInviteRequest;
import com.cpt202.backend.dto.flow.PublishProjectRequest;
import com.cpt202.backend.module5.service.TeacherApplicationDecisionService;
import com.cpt202.backend.module6.service.TeacherApplicationToolsService;
import com.cpt202.backend.module6.service.TeacherProjectPublishService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("TeacherApplicationToolsService Unit Tests")
class TeacherApplicationToolsServiceUnitTest {

    @Test
    @DisplayName("应该创建服务实例")
    void shouldCreateServiceInstance() {
        TeacherApplicationDecisionService decisionService = mock(TeacherApplicationDecisionService.class);
        TeacherProjectPublishService publishService = mock(TeacherProjectPublishService.class);

        TeacherApplicationToolsService service = new TeacherApplicationToolsService(decisionService, publishService);

        assertThat(service).isNotNull();
    }

    @Test
    @DisplayName("应该委派inviteInterview到TeacherApplicationDecisionService")
    void shouldDelegateInviteInterviewToDependency() {
        TeacherApplicationDecisionService decisionService = mock(TeacherApplicationDecisionService.class);
        TeacherProjectPublishService publishService = mock(TeacherProjectPublishService.class);
        TeacherApplicationToolsService service = new TeacherApplicationToolsService(decisionService, publishService);

        Result<Void> mockResult = Result.success("Invited", null);
        when(decisionService.inviteInterview(anyLong(), anyLong(), any(InterviewInviteRequest.class)))
            .thenReturn(mockResult);

        InterviewInviteRequest request = new InterviewInviteRequest();
        request.setSlots(List.of("2026-05-10 10:00"));

        Result<Void> result = service.inviteInterview(1L, 2L, request);

        assertThat(result).isEqualTo(mockResult);
        verify(decisionService).inviteInterview(1L, 2L, request);
    }

    @Test
    @DisplayName("应该委派batchScheduleInterviews到TeacherApplicationDecisionService")
    void shouldDelegateBatchScheduleToDependency() {
        TeacherApplicationDecisionService decisionService = mock(TeacherApplicationDecisionService.class);
        TeacherProjectPublishService publishService = mock(TeacherProjectPublishService.class);
        TeacherApplicationToolsService service = new TeacherApplicationToolsService(decisionService, publishService);

        Result<Void> mockResult = Result.success("Scheduled", null);
        when(decisionService.batchScheduleInterviews(anyLong(), any(BatchScheduleRequest.class), any(HttpServletRequest.class)))
            .thenReturn(mockResult);

        BatchScheduleRequest request = new BatchScheduleRequest(
            List.of(1L),
            "online",
            "https://zoom.us/meeting",
            List.of("2026-05-10 10:00", "2026-05-11 14:00")
        );
        HttpServletRequest servletRequest = mock(HttpServletRequest.class);

        Result<Void> result = service.batchScheduleInterviews(1L, request, servletRequest);

        assertThat(result).isEqualTo(mockResult);
        verify(decisionService).batchScheduleInterviews(1L, request, servletRequest);
    }

    @Test
    @DisplayName("应该委派publishProject到TeacherProjectPublishService")
    void shouldDelegatePublishProjectToDependency() {
        TeacherApplicationDecisionService decisionService = mock(TeacherApplicationDecisionService.class);
        TeacherProjectPublishService publishService = mock(TeacherProjectPublishService.class);
        TeacherApplicationToolsService service = new TeacherApplicationToolsService(decisionService, publishService);

        Result<Void> mockResult = Result.success("Published", null);
        when(publishService.publishProject(anyLong(), any(PublishProjectRequest.class)))
            .thenReturn(mockResult);

        PublishProjectRequest request = new PublishProjectRequest(
            "New Project",
            "NEW-PROJECT",
            5,
            null,
            "Engineering",
            null,
            "Description",
            List.of()
        );

        Result<Void> result = service.publishProject(1L, request);

        assertThat(result).isEqualTo(mockResult);
        verify(publishService).publishProject(1L, request);
    }

    @Test
    @DisplayName("应该传递正确的参数到委派方法")
    void shouldPassCorrectParametersToDelegateMethods() {
        TeacherApplicationDecisionService decisionService = mock(TeacherApplicationDecisionService.class);
        TeacherProjectPublishService publishService = mock(TeacherProjectPublishService.class);
        TeacherApplicationToolsService service = new TeacherApplicationToolsService(decisionService, publishService);

        Result<Void> mockResult = Result.success("Success", null);
        when(publishService.publishProject(anyLong(), any(PublishProjectRequest.class)))
            .thenReturn(mockResult);

        Long accountId = 123L;
        PublishProjectRequest request = new PublishProjectRequest(
            "Title",
            "CODE",
            10,
            12,
            "Dept",
            null,
            "Desc",
            List.of("Q1", "Q2")
        );

        service.publishProject(accountId, request);

        verify(publishService).publishProject(accountId, request);
    }
}
