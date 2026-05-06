package com.cpt202.backend.module8.service;

import com.cpt202.backend.dto.flow.StudentWorkspaceResponse;
import com.cpt202.backend.dto.flow.TeacherWorkspaceProjectResponse;
import com.cpt202.backend.dto.flow.TeacherWorkspaceResponse;
import com.cpt202.backend.dto.flow.WorkspaceClosureResponse;
import com.cpt202.backend.dto.flow.WorkspaceEvaluationResponse;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.Evaluation;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectClosure;
import com.cpt202.backend.entity.ProjectMember;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.SystemPolicySettings;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ProjectClosureStatus;
import com.cpt202.backend.enums.ProjectMemberStatus;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.EvaluationRepository;
import com.cpt202.backend.repository.ProjectMemberRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class WorkspaceMapper {

    // 这里集中做 DTO 组装，避免读 service 里混入大量字段拼装逻辑。
    private final AccountRepository accountRepository;
    private final ApplicationRepository applicationRepository;
    private final EvaluationRepository evaluationRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final WorkspaceAccessService workspaceAccessService;
    private final WorkspaceClosureService workspaceClosureService;

    public WorkspaceMapper(
        AccountRepository accountRepository,
        ApplicationRepository applicationRepository,
        EvaluationRepository evaluationRepository,
        ProjectMemberRepository projectMemberRepository,
        WorkspaceAccessService workspaceAccessService,
        WorkspaceClosureService workspaceClosureService
    ) {
        this.accountRepository = accountRepository;
        this.applicationRepository = applicationRepository;
        this.evaluationRepository = evaluationRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.workspaceAccessService = workspaceAccessService;
        this.workspaceClosureService = workspaceClosureService;
    }

    // 学生项目卡片：项目基本信息 + closure 状态 + 老师评价反馈。
    public StudentWorkspaceResponse.ProjectWorkspaceCard toStudentWorkspaceCard(ProjectMember member, SystemPolicySettings settings) {
        Project project = member.getProject();
        Teacher teacher = project.getTeacher();
        Account teacherAccount = findTeacherAccount(teacher);
        ProjectClosure closure = workspaceClosureService.findProjectClosure(project.getProjectCode()).orElse(null);
        ProjectClosureStatus closureStatus = workspaceClosureService.closureStatus(closure);
        return StudentWorkspaceResponse.ProjectWorkspaceCard.builder()
            .id(member.getMemberId())
            .memberId(member.getMemberId())
            .projectCode(project.getProjectCode())
            .title(project.getTitle())
            .description(project.getDescription())
            .teacher(teacher == null ? null : teacher.getName())
            .teacherName(teacher == null ? null : teacher.getName())
            .teacherDepartment(teacher == null ? null : teacher.getDepartment())
            .teacherEmail(teacherAccount == null ? null : teacherAccount.getEmail())
            .teacherAvatarUrl(teacher == null ? null : teacher.getAvatarUrl())
            .teacherProfileSummary(teacher == null ? null : teacher.getProfileSummary())
            .role(member.getRole())
            .memberStatus(member.getStatus())
            .projectStatus(project.getStatus())
            .joinTime(member.getJoinTime())
            .terminationReason(member.getTerminationReason())
            .teacherFeedback(member.getTeacherFeedback())
            .canRequestTermination(member.getStatus() == ProjectMemberStatus.ACTIVE && closureStatus == ProjectClosureStatus.OPEN && !Boolean.TRUE.equals(settings.getSecondRoundEnabled()))
            .closure(toWorkspaceClosureResponse(project, closure, true))
            .evaluation(toStudentWorkspaceEvaluationResponse(member))
            .build();
    }

    // 老师成员卡片：成员基本信息、退出申请状态、老师自己的评价状态。
    public TeacherWorkspaceResponse.MemberWorkspaceCard toTeacherWorkspaceCard(ProjectMember member, SystemPolicySettings settings) {
        Student student = member.getStudent();
        Project project = member.getProject();
        return TeacherWorkspaceResponse.MemberWorkspaceCard.builder()
            .id(member.getMemberId())
            .memberId(member.getMemberId())
            .applicationId(resolveWorkspaceApplicationId(member))
            .studentId(student.getStudentId())
            .studentNo(student.getStudentNo())
            .studentName(student.getName())
            .department(student.getDepartment())
            .major(student.getMajor())
            .grade(student.getGrade())
            .projectCode(project.getProjectCode())
            .projectTitle(project.getTitle())
            .role(member.getRole())
            .status(member.getStatus())
            .joinTime(member.getJoinTime())
            .terminationReason(member.getTerminationReason())
            .teacherFeedback(member.getTeacherFeedback())
            .canDecideTermination(member.getStatus() == ProjectMemberStatus.PENDING_TERMINATION && !Boolean.TRUE.equals(settings.getSecondRoundEnabled()))
            .evaluation(toTeacherWorkspaceEvaluationResponse(member))
            .build();
    }

    // 老师 Workspace 首页里的项目卡片。Completed 表示项目完成，evaluationOpen 表示还可以提交评价。
    public TeacherWorkspaceResponse.ProjectWorkspaceCard toTeacherWorkspaceProjectCard(Project project) {
        ProjectClosure closure = workspaceClosureService.findProjectClosure(project.getProjectCode()).orElse(null);
        ProjectClosureStatus status = workspaceClosureService.closureStatus(closure);
        int pendingTerminationCount = (int) projectMemberRepository.findByProjectProjectCode(project.getProjectCode()).stream()
            .filter(member -> member.getStatus() == ProjectMemberStatus.PENDING_TERMINATION)
            .count();
        return TeacherWorkspaceResponse.ProjectWorkspaceCard.builder()
            .projectCode(project.getProjectCode())
            .title(project.getTitle())
            .currentMembers(project.getCurrentMembers())
            .capacity(project.getCapacity())
            .projectStatus(project.getStatus())
            .closureStatus(status.name())
            .pendingTerminationCount(pendingTerminationCount)
            .evaluationOpen(workspaceClosureService.canSubmitEvaluation(closure))
            .completed(status == ProjectClosureStatus.COMPLETED || project.getStatus() == ProjectStatus.COMPLETED)
            .canManage(status != ProjectClosureStatus.COMPLETED)
            .build();
    }

    // 老师项目详情页：上半部分项目/closure，下半部分 teamMembers。
    public TeacherWorkspaceProjectResponse toTeacherWorkspaceProjectResponse(Project project) {
        SystemPolicySettings settings = workspaceAccessService.getSettings();
        List<TeacherWorkspaceResponse.MemberWorkspaceCard> teamMembers = projectMemberRepository.findByProjectProjectCode(project.getProjectCode()).stream()
            .sorted(Comparator
                .comparing((ProjectMember member) -> member.getStatus() == ProjectMemberStatus.PENDING_TERMINATION ? 0 : 1)
                .thenComparing(ProjectMember::getJoinTime, Comparator.nullsLast(Comparator.reverseOrder())))
            .map(member -> toTeacherWorkspaceCard(member, settings))
            .toList();
        return TeacherWorkspaceProjectResponse.builder()
            .project(
                TeacherWorkspaceProjectResponse.ProjectHeader.builder()
                    .projectCode(project.getProjectCode())
                    .title(project.getTitle())
                    .description(project.getDescription())
                    .capacity(project.getCapacity())
                    .currentMembers(project.getCurrentMembers())
                    .status(project.getStatus())
                    .teacherName(project.getTeacher() == null ? null : project.getTeacher().getName())
                    .build()
            )
            .closure(toWorkspaceClosureResponse(project, workspaceClosureService.findProjectClosure(project.getProjectCode()).orElse(null), false))
            .teamMembers(teamMembers)
            .build();
    }

    // Closure response 是 Workspace 最容易看乱的部分：poster、summary、完成状态、评价计数都在这里。
    private WorkspaceClosureResponse toWorkspaceClosureResponse(Project project, ProjectClosure closure, boolean includeStudentEvaluationStats) {
        if (project == null && closure != null) {
            project = closure.getProject();
        }
        if (project == null) {
            return null;
        }
        ProjectClosureStatus status = workspaceClosureService.closureStatus(closure);
        List<ProjectMember> members = projectMemberRepository.findByProjectProjectCode(project.getProjectCode());
        Set<Long> activeMemberIds = members.stream()
            .filter(member -> member.getStatus() == ProjectMemberStatus.ACTIVE)
            .filter(member -> !workspaceClosureService.isEvaluationExempt(member))
            .map(ProjectMember::getMemberId)
            .collect(Collectors.toSet());
        List<Evaluation> evaluations = evaluationRepository.findByProjectMemberProjectProjectCode(project.getProjectCode());
        int studentEvaluationCompletedCount = (int) evaluations.stream()
            .filter(evaluation -> evaluation.getProjectMember() != null && activeMemberIds.contains(evaluation.getProjectMember().getMemberId()))
            .filter(evaluation -> Boolean.TRUE.equals(evaluation.getIsStudentEvaluated()))
            .count();
        int teacherEvaluationCompletedCount = (int) evaluations.stream()
            .filter(evaluation -> evaluation.getProjectMember() != null && activeMemberIds.contains(evaluation.getProjectMember().getMemberId()))
            .filter(evaluation -> Boolean.TRUE.equals(evaluation.getIsTeacherEvaluated()))
            .count();
        int pendingTerminationCount = (int) members.stream()
            .filter(member -> member.getStatus() == ProjectMemberStatus.PENDING_TERMINATION)
            .count();

        // 学生端需要看 studentEvaluationCompletedCount；老师详情页暂时不展示学生提交数量。
        return WorkspaceClosureResponse.builder()
            .projectCode(project.getProjectCode())
            .closureStatus(status)
            .posterUrl(closure == null ? null : closure.getPosterUrl())
            .posterOriginalFilename(closure == null ? null : closure.getPosterOriginalFilename())
            .posterUpdatedByName(closure == null || closure.getPosterUpdatedBy() == null ? null : WorkspaceText.resolveActorName(closure.getPosterUpdatedBy()))
            .posterUpdatedAt(closure == null ? null : closure.getPosterUpdatedAt())
            .posterPublishDecision(workspaceClosureService.resolvePosterPublishDecision(closure))
            .posterPublished(workspaceClosureService.isPosterPublished(closure))
            .projectSummary(closure == null ? null : closure.getProjectSummary())
            .summaryUpdatedByName(closure == null || closure.getSummaryUpdatedBy() == null ? null : WorkspaceText.resolveActorName(closure.getSummaryUpdatedBy()))
            .summaryUpdatedAt(closure == null ? null : closure.getSummaryUpdatedAt())
            .evaluationOpenedAt(closure == null ? null : closure.getEvaluationOpenedAt())
            .finalizedAt(closure == null ? null : closure.getFinalizedAt())
            .finalizedByName(closure == null || closure.getFinalizedBy() == null ? null : WorkspaceText.resolveActorName(closure.getFinalizedBy()))
            .activeMemberCount(activeMemberIds.size())
            .pendingTerminationCount(pendingTerminationCount)
            .studentEvaluationCompletedCount(includeStudentEvaluationStats ? studentEvaluationCompletedCount : 0)
            .teacherEvaluationCompletedCount(teacherEvaluationCompletedCount)
            .canUpload(status == ProjectClosureStatus.OPEN)
            .canSubmitStudentEvaluation(workspaceClosureService.canSubmitEvaluation(closure))
            .canSubmitTeacherEvaluation(workspaceClosureService.canSubmitEvaluation(closure))
            .completed(status == ProjectClosureStatus.COMPLETED || project.getStatus() == ProjectStatus.COMPLETED)
            .build();
    }

    // 学生端能看到老师 feedback，也能知道自己是否已提交；但不把自己的原文再暴露给老师。
    private WorkspaceEvaluationResponse toStudentWorkspaceEvaluationResponse(ProjectMember member) {
        Evaluation evaluation = evaluationRepository.findByProjectMemberMemberId(member.getMemberId()).orElse(null);
        return WorkspaceEvaluationResponse.builder()
            .studentEvaluated(evaluation != null && Boolean.TRUE.equals(evaluation.getIsStudentEvaluated()))
            .studentRating(null)
            .studentReview(null)
            .studentSurvey(null)
            .teacherEvaluated(evaluation != null && Boolean.TRUE.equals(evaluation.getIsTeacherEvaluated()))
            .teacherAdvice(evaluation == null ? null : evaluation.getTeacherAdvice())
            .teacherSurvey(evaluation == null ? null : evaluation.getTeacherSurvey())
            .build();
    }

    // 老师端只看老师评价字段；学生评价内容保持匿名边界，不在这里返回。
    private WorkspaceEvaluationResponse toTeacherWorkspaceEvaluationResponse(ProjectMember member) {
        Evaluation evaluation = evaluationRepository.findByProjectMemberMemberId(member.getMemberId()).orElse(null);
        return WorkspaceEvaluationResponse.builder()
            .studentEvaluated(false)
            .studentRating(null)
            .studentReview(null)
            .studentSurvey(null)
            .teacherEvaluated(evaluation != null && Boolean.TRUE.equals(evaluation.getIsTeacherEvaluated()))
            .teacherAdvice(evaluation == null ? null : evaluation.getTeacherAdvice())
            .teacherSurvey(evaluation == null ? null : evaluation.getTeacherSurvey())
            .build();
    }

    // 老师从 Workspace 点学生卡片去候选人资料页时，需要带上原 applicationId。
    private Long resolveWorkspaceApplicationId(ProjectMember member) {
        if (member == null || member.getProject() == null || member.getStudent() == null) {
            return null;
        }
        Long studentId = member.getStudent().getStudentId();
        return applicationRepository.findByProjectProjectCode(member.getProject().getProjectCode()).stream()
            .filter(application -> application.getStudent() != null && Objects.equals(application.getStudent().getStudentId(), studentId))
            .filter(application -> application.getStatus() == ApplicationStatus.ACCEPTED || application.getStatus() == ApplicationStatus.PROVISIONAL_ACCEPTED)
            .sorted(Comparator.comparing(Application::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
            .map(Application::getApplicationId)
            .findFirst()
            .orElse(null);
    }

    // 学生卡片展示老师邮箱时，需要从 teacher 反查对应账号。
    private Account findTeacherAccount(Teacher teacher) {
        if (teacher == null || teacher.getTeacherId() == null) {
            return null;
        }
        return accountRepository.findByTeacherTeacherId(teacher.getTeacherId()).orElse(null);
    }
}
