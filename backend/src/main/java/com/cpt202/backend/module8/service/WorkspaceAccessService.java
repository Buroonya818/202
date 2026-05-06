package com.cpt202.backend.module8.service;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectMember;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.SystemPolicySettings;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ProjectMemberStatus;
import com.cpt202.backend.enums.RecommendationPolicy;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ProjectMemberRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.SystemPolicySettingsRepository;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class WorkspaceAccessService {

    // Workspace 里反复用到的账号、角色和项目权限检查集中放这里。
    private final AccountRepository accountRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final SystemPolicySettingsRepository systemPolicySettingsRepository;

    public WorkspaceAccessService(
        AccountRepository accountRepository,
        ProjectRepository projectRepository,
        ProjectMemberRepository projectMemberRepository,
        SystemPolicySettingsRepository systemPolicySettingsRepository
    ) {
        this.accountRepository = accountRepository;
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.systemPolicySettingsRepository = systemPolicySettingsRepository;
    }

    // 最基础的账号读取，后面学生/老师检查都从这里开始。
    public Account getAccount(Long accountId) {
        return accountRepository.findById(accountId).orElseThrow(() -> new IllegalArgumentException("Account not found"));
    }

    // 学生接口必须拿到真实 student 资料，不能只看 identity 字段。
    public Account getStudentAccount(Long accountId) {
        Account account = getAccount(accountId);
        if (account.getIdentity() != AccountIdentity.STUDENT || account.getStudent() == null) {
            throw new IllegalArgumentException("Student account required");
        }
        return account;
    }

    public Student getStudentByAccount(Long accountId) {
        return getStudentAccount(accountId).getStudent();
    }

    // 老师接口同理，后续还会用 teacherId 判断项目归属。
    public Teacher getTeacherByAccount(Long accountId) {
        Account account = getAccount(accountId);
        if (account.getIdentity() != AccountIdentity.TEACHER || account.getTeacher() == null) {
            throw new IllegalArgumentException("Teacher account required");
        }
        return account.getTeacher();
    }

    // 老师只能管理自己发布的项目。Workspace 的老师侧写操作都会走这里。
    public Project getTeacherOwnedProject(Long teacherId, String projectCode) {
        Project project = projectRepository.findById(projectCode)
            .orElseThrow(() -> new IllegalArgumentException("Project not found"));
        if (project.getTeacher() == null || !Objects.equals(project.getTeacher().getTeacherId(), teacherId)) {
            throw new IllegalArgumentException("You can only manage your own project");
        }
        return project;
    }

    // 学生只能操作自己 ACTIVE 状态的项目成员记录。
    public ProjectMember getActiveStudentProjectMember(Long studentId, String projectCode) {
        ProjectMember member = projectMemberRepository.findByStudentStudentId(studentId).stream()
            .filter(candidate -> Objects.equals(candidate.getProject().getProjectCode(), projectCode))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Project membership not found"));
        if (member.getStatus() != ProjectMemberStatus.ACTIVE) {
            throw new IllegalArgumentException("Only active project members can perform this action");
        }
        return member;
    }

    // 系统策略只有一行配置。没有时补一行默认值，避免页面读取时空指针。
    public SystemPolicySettings getSettings() {
        return systemPolicySettingsRepository.findAll().stream()
            .findFirst()
            .orElseGet(() -> systemPolicySettingsRepository.save(
                SystemPolicySettings.builder().recommendationPolicy(RecommendationPolicy.DEFAULT).build()
            ));
    }
}
