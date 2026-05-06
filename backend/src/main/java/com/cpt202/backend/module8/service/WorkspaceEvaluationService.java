package com.cpt202.backend.module8.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.StudentProjectEvaluationRequest;
import com.cpt202.backend.dto.flow.TeacherProjectEvaluationRequest;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Evaluation;
import com.cpt202.backend.entity.ProjectClosure;
import com.cpt202.backend.entity.ProjectMember;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.ProjectMemberStatus;
import com.cpt202.backend.repository.EvaluationRepository;
import com.cpt202.backend.repository.ProjectClosureRepository;
import com.cpt202.backend.repository.ProjectMemberRepository;
import com.cpt202.backend.shared.service.OperationLogService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorkspaceEvaluationService {

    // 学生评价和老师评价都存到 EVALUATION 表，但两边能看到的内容不同。
    private final EvaluationRepository evaluationRepository;
    private final ProjectClosureRepository projectClosureRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final OperationLogService operationLogService;
    private final WorkspaceAccessService workspaceAccessService;
    private final WorkspaceClosureService workspaceClosureService;

    public WorkspaceEvaluationService(
        EvaluationRepository evaluationRepository,
        ProjectClosureRepository projectClosureRepository,
        ProjectMemberRepository projectMemberRepository,
        OperationLogService operationLogService,
        WorkspaceAccessService workspaceAccessService,
        WorkspaceClosureService workspaceClosureService
    ) {
        this.evaluationRepository = evaluationRepository;
        this.projectClosureRepository = projectClosureRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.operationLogService = operationLogService;
        this.workspaceAccessService = workspaceAccessService;
        this.workspaceClosureService = workspaceClosureService;
    }

    // 学生提交项目体验评价。内容会存储，但老师侧不会暴露学生的具体评价。
    @Transactional
    public Result<Void> submitStudentProjectEvaluation(
        Long accountId,
        String projectCode,
        StudentProjectEvaluationRequest body,
        HttpServletRequest request
    ) {
        Account account = workspaceAccessService.getStudentAccount(accountId);
        ProjectMember member = workspaceAccessService.getActiveStudentProjectMember(account.getStudent().getStudentId(), projectCode);
        ProjectClosure closure = projectClosureRepository.findById(projectCode)
            .orElseThrow(() -> new IllegalArgumentException("Project closure has not been started"));
        if (!workspaceClosureService.canSubmitEvaluation(closure)) {
            return Result.failure(400, "Project evaluation is not open");
        }
        if (workspaceClosureService.isEvaluationExempt(member)) {
            return Result.failure(400, "This member is exempt from project evaluation");
        }
        // 前端也会校验一次，这里是后端兜底，防止直接调 API 写入脏数据。
        if (body == null || body.rating() == null || body.rating() < 1 || body.rating() > 5) {
            return Result.failure(400, "Teacher rating must be between 1 and 5");
        }
        String review = WorkspaceText.normalizeNullableText(body.review());
        if (review == null) {
            return Result.failure(400, "Written review is required");
        }

        Evaluation evaluation = findOrCreateEvaluation(member);
        evaluation.setStudentRating(body.rating());
        evaluation.setStudentReview(review);
        evaluation.setStudentSurvey(body.survey());
        evaluation.setIsStudentEvaluated(true);
        evaluationRepository.save(evaluation);
        operationLogService.log(accountId, "STUDENT_PROJECT_EVALUATION_SUBMITTED", projectCode, "Student submitted project evaluation", true, request);
        return Result.success("Student project evaluation submitted", null);
    }

    // 老师给某个成员写评价。这个状态用于老师端 Evaluated 水印。
    @Transactional
    public Result<Void> submitTeacherProjectEvaluation(
        Long accountId,
        String projectCode,
        Long memberId,
        TeacherProjectEvaluationRequest body,
        HttpServletRequest request
    ) {
        workspaceAccessService.getAccount(accountId);
        Teacher teacher = workspaceAccessService.getTeacherByAccount(accountId);
        workspaceAccessService.getTeacherOwnedProject(teacher.getTeacherId(), projectCode);
        ProjectMember member = projectMemberRepository.findById(memberId)
            .orElseThrow(() -> new IllegalArgumentException("Project member not found"));
        if (!Objects.equals(member.getProject().getProjectCode(), projectCode)) {
            return Result.failure(400, "Member does not belong to this project");
        }
        if (member.getStatus() != ProjectMemberStatus.ACTIVE) {
            return Result.failure(400, "Only active members can be evaluated");
        }
        ProjectClosure closure = projectClosureRepository.findById(projectCode)
            .orElseThrow(() -> new IllegalArgumentException("Project closure has not been started"));
        if (!workspaceClosureService.canSubmitEvaluation(closure)) {
            return Result.failure(400, "Project evaluation is not open");
        }
        if (workspaceClosureService.isEvaluationExempt(member)) {
            return Result.failure(400, "This member is exempt from project evaluation");
        }

        // 老师评价目前最重要的内容是 teacherAdvice，学生端会看到这段反馈。
        String advice = body == null ? null : WorkspaceText.normalizeNullableText(body.teacherAdvice());
        if (advice == null) {
            return Result.failure(400, "Teacher advice is required");
        }
        Evaluation evaluation = findOrCreateEvaluation(member);
        evaluation.setTeacherAdvice(advice);
        evaluation.setTeacherSurvey(body.survey());
        evaluation.setIsTeacherEvaluated(true);
        evaluationRepository.save(evaluation);
        operationLogService.log(accountId, "TEACHER_PROJECT_EVALUATION_SUBMITTED", String.valueOf(memberId), "Teacher submitted project member evaluation", true, request);
        return Result.success("Teacher project evaluation submitted", null);
    }

    // 一名成员只对应一条评价记录，学生字段和老师字段写在同一行。
    private Evaluation findOrCreateEvaluation(ProjectMember member) {
        return evaluationRepository.findByProjectMemberMemberId(member.getMemberId()).orElseGet(() ->
            evaluationRepository.save(
                Evaluation.builder()
                    .projectMember(member)
                    .isStudentEvaluated(false)
                    .isTeacherEvaluated(false)
                    .build()
            )
        );
    }
}
