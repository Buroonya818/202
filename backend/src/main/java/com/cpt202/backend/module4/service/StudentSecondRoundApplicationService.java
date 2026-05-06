package com.cpt202.backend.module4.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.SubmitApplicationRequest;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.ApplicationQuestionAnswer;
import com.cpt202.backend.entity.ApplicationSubmission;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectApplicationQuestion;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.enums.ApplicationRound;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ProjectMemberRole;
import com.cpt202.backend.repository.ApplicationQuestionAnswerRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.ApplicationSubmissionRepository;
import com.cpt202.backend.repository.ProjectApplicationQuestionRepository;
import com.cpt202.backend.shared.service.OperationLogService;
import com.cpt202.backend.shared.service.SecondRoundPolicyService;
import com.cpt202.backend.util.ResumeMetadataUtils;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentSecondRoundApplicationService {

    private final ApplicationRepository applicationRepository;
    private final ApplicationSubmissionRepository applicationSubmissionRepository;
    private final ProjectApplicationQuestionRepository projectApplicationQuestionRepository;
    private final ApplicationQuestionAnswerRepository applicationQuestionAnswerRepository;
    private final OperationLogService operationLogService;
    private final SecondRoundPolicyService secondRoundPolicyService;

    public StudentSecondRoundApplicationService(
        ApplicationRepository applicationRepository,
        ApplicationSubmissionRepository applicationSubmissionRepository,
        ProjectApplicationQuestionRepository projectApplicationQuestionRepository,
        ApplicationQuestionAnswerRepository applicationQuestionAnswerRepository,
        OperationLogService operationLogService,
        SecondRoundPolicyService secondRoundPolicyService
    ) {
        this.applicationRepository = applicationRepository;
        this.applicationSubmissionRepository = applicationSubmissionRepository;
        this.projectApplicationQuestionRepository = projectApplicationQuestionRepository;
        this.applicationQuestionAnswerRepository = applicationQuestionAnswerRepository;
        this.operationLogService = operationLogService;
        this.secondRoundPolicyService = secondRoundPolicyService;
    }

    public String validateStudentSecondRoundSubmission(Project project, List<Application> existingApplications) {
        if (!secondRoundPolicyService.isEligibleSecondRoundProject(project)) {
            return "This project is not open for second-round selection";
        }
        if (existingApplications.stream().anyMatch(application -> application.getApplicationRound() == ApplicationRound.SECOND_ROUND)) {
            return "Students can only submit one second-round preference";
        }
        return null;
    }

    @Transactional
    public Result<Void> submitStudentSecondRoundApplication(
        Long actorAccountId,
        Student student,
        Project project,
        SubmitApplicationRequest request,
        List<Application> existingApplications
    ) {
        String validationMessage = validateStudentSecondRoundSubmission(project, existingApplications);
        if (validationMessage != null) {
            return Result.failure(400, validationMessage);
        }
        if (!studentResumeMetadataContainsUrl(student, request.getSelectedResumeUrl())) {
            return Result.failure(400, "You must choose one of your existing resume metadata items");
        }

        List<ProjectApplicationQuestion> projectQuestions = projectApplicationQuestionRepository
            .findByProjectProjectCodeOrderBySortOrderAsc(project.getProjectCode());
        Result<Void> questionValidation = validateQuestionAnswers(projectQuestions, request);
        if (questionValidation != null) {
            return questionValidation;
        }

        Application application = Application.builder()
            .project(project)
            .teacher(project.getTeacher())
            .student(student)
            .applyTime(LocalDateTime.now())
            .status(ApplicationStatus.PENDING)
            .applicationRound(ApplicationRound.SECOND_ROUND)
            .build();
        application = applicationRepository.save(application);
        saveSubmissionSnapshot(application, request);
        saveQuestionAnswers(application, projectQuestions, request);
        logFlowEvent(actorAccountId, "APPLICATION_SUBMITTED", application, project, student.getName() + " submitted a second-round application");
        return Result.success("Application submitted", null);
    }

    private Result<Void> validateQuestionAnswers(List<ProjectApplicationQuestion> questions, SubmitApplicationRequest request) {
        Set<Long> projectQuestionIds = questions.stream()
            .map(ProjectApplicationQuestion::getQuestionId)
            .collect(Collectors.toSet());
        Map<Long, String> answerByQuestionId = new HashMap<>();
        for (SubmitApplicationRequest.QuestionAnswerRequest answer : optionalQuestionAnswers(request)) {
            Long questionId = answer.questionId();
            if (questionId == null || !projectQuestionIds.contains(questionId)) {
                return Result.failure(400, "Additional question does not belong to this project.");
            }
            String answerText = normalizeNullableText(answer.answerText());
            if (answerText != null && answerText.length() > 1000) {
                return Result.failure(400, "Additional question answer must be at most 1000 characters.");
            }
            answerByQuestionId.put(questionId, answerText);
        }

        for (ProjectApplicationQuestion question : questions) {
            if (Boolean.TRUE.equals(question.getRequired())
                && normalizeNullableText(answerByQuestionId.get(question.getQuestionId())) == null) {
                return Result.failure(400, "Please answer all additional project questions.");
            }
        }
        return null;
    }

    private boolean studentResumeMetadataContainsUrl(Student student, String selectedResumeUrl) {
        String normalizedUrl = normalizeNullableText(selectedResumeUrl);
        if (normalizedUrl == null) {
            return false;
        }
        return ResumeMetadataUtils.normalize(student.getResumeMetadata()).stream()
            .map(item -> item.get("url"))
            .anyMatch(url -> normalizedUrl.equals(url));
    }

    private void saveQuestionAnswers(
        Application application,
        List<ProjectApplicationQuestion> questions,
        SubmitApplicationRequest request
    ) {
        Map<Long, String> answerByQuestionId = new HashMap<>();
        for (SubmitApplicationRequest.QuestionAnswerRequest answer : optionalQuestionAnswers(request)) {
            answerByQuestionId.put(answer.questionId(), normalizeNullableText(answer.answerText()));
        }

        List<ApplicationQuestionAnswer> rows = questions.stream()
            .map(question -> {
                String answerText = answerByQuestionId.get(question.getQuestionId());
                if (answerText == null) {
                    return null;
                }
                return ApplicationQuestionAnswer.builder()
                    .application(application)
                    .question(question)
                    .answerText(answerText)
                    .build();
            })
            .filter(row -> row != null)
            .toList();
        applicationQuestionAnswerRepository.saveAll(rows);
    }

    private void saveSubmissionSnapshot(Application application, SubmitApplicationRequest request) {
        boolean groupLeaderRequest = Boolean.TRUE.equals(request.getGroupLeaderRequest());
        applicationSubmissionRepository.save(ApplicationSubmission.builder()
            .application(application)
            .coverLetter(request.getMotivation().trim())
            .selectedResumeUrl(request.getSelectedResumeUrl().trim())
            .selectedResumeLabel(resolveResumeLabel(request.getSelectedResumeLabel(), request.getSelectedResumeUrl()))
            .groupLeaderRequest(groupLeaderRequest)
            .requestedRole(groupLeaderRequest ? ProjectMemberRole.GROUP_LEADER : ProjectMemberRole.MEMBER)
            .build());
    }

    private String resolveResumeLabel(String requestedLabel, String selectedResumeUrl) {
        String normalizedLabel = normalizeNullableText(requestedLabel);
        if (normalizedLabel != null) {
            return normalizedLabel.length() > 100 ? normalizedLabel.substring(0, 100) : normalizedLabel;
        }
        String normalizedUrl = normalizeNullableText(selectedResumeUrl);
        if (normalizedUrl == null) {
            return null;
        }
        int slash = normalizedUrl.lastIndexOf('/');
        String fallback = slash >= 0 ? normalizedUrl.substring(slash + 1) : normalizedUrl;
        int query = fallback.indexOf('?');
        if (query >= 0) {
            fallback = fallback.substring(0, query);
        }
        int hash = fallback.indexOf('#');
        if (hash >= 0) {
            fallback = fallback.substring(0, hash);
        }
        return fallback.length() > 100 ? fallback.substring(0, 100) : fallback;
    }

    private List<SubmitApplicationRequest.QuestionAnswerRequest> optionalQuestionAnswers(SubmitApplicationRequest request) {
        return request.getQuestionAnswers() == null ? List.of() : request.getQuestionAnswers();
    }

    private String normalizeNullableText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private void logFlowEvent(
        Long actorAccountId,
        String actionType,
        Application application,
        Project project,
        String description
    ) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("applicationId", application.getApplicationId());
        metadata.put("projectCode", project.getProjectCode());
        metadata.put("projectTitle", project.getTitle());
        metadata.put("teacherId", application.getTeacher().getTeacherId());
        metadata.put("teacherName", application.getTeacher().getName());
        metadata.put("studentId", application.getStudent().getStudentId());
        metadata.put("studentName", application.getStudent().getName());
        metadata.put("selectedSlot", null);
        metadata.put("interviewSlots", null);
        operationLogService.log(actorAccountId, actionType, String.valueOf(application.getApplicationId()), description, true, null, metadata);
    }
}
