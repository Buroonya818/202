package com.cpt202.backend.module6.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.flow.PublishProjectRequest;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectApplicationQuestion;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ProjectApplicationQuestionRepository;
import com.cpt202.backend.repository.ProjectRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TeacherProjectPublishService {

    private final AccountRepository accountRepository;
    private final ProjectRepository projectRepository;
    private final ProjectApplicationQuestionRepository projectApplicationQuestionRepository;

    public TeacherProjectPublishService(
        AccountRepository accountRepository,
        ProjectRepository projectRepository,
        ProjectApplicationQuestionRepository projectApplicationQuestionRepository
    ) {
        this.accountRepository = accountRepository;
        this.projectRepository = projectRepository;
        this.projectApplicationQuestionRepository = projectApplicationQuestionRepository;
    }

    @Transactional
    public Result<Void> publishProject(Long accountId, PublishProjectRequest request) {
        Teacher teacher = getTeacherByAccount(accountId);
        if (projectRepository.existsById(request.projectCode())) {
            return Result.failure(400, "Project code already exists: " + request.projectCode());
        }

        Project project = Project.builder()
            .projectCode(request.projectCode())
            .title(request.title())
            .description(request.description())
            .capacity(request.capacity())
            .currentMembers(0)
            .raPositions(request.offerLimit() != null ? request.offerLimit() : request.capacity())
            .requiredSkills(List.of())
            .tags(request.department() != null ? List.of(request.department()) : List.of("General"))
            .status(ProjectStatus.AVAILABLE)
            .teacher(teacher)
            .createdAt(LocalDateTime.now())
            .build();

        Project savedProject = projectRepository.save(project);
        projectApplicationQuestionRepository.saveAll(buildApplicationQuestions(savedProject, request.additionalQuestions()));
        return Result.success("Project published successfully", null);
    }

    private List<ProjectApplicationQuestion> buildApplicationQuestions(Project project, List<String> rawQuestions) {
        List<String> questions = rawQuestions == null ? List.of() : rawQuestions;
        List<ProjectApplicationQuestion> rows = new ArrayList<>();
        for (String rawQuestion : questions) {
            String text = normalizeNullableText(rawQuestion);
            if (text != null) {
                rows.add(ProjectApplicationQuestion.builder()
                    .project(project)
                    .questionText(text.length() > 500 ? text.substring(0, 500) : text)
                    .sortOrder(rows.size())
                    .required(true)
                    .build());
            }
        }
        return rows;
    }

    private Teacher getTeacherByAccount(Long accountId) {
        Account account = accountRepository.findById(accountId)
            .orElseThrow(() -> new IllegalArgumentException("Account not found"));
        if (account.getIdentity() != AccountIdentity.TEACHER || account.getTeacher() == null) {
            throw new IllegalArgumentException("Teacher account required");
        }
        return account.getTeacher();
    }

    private String normalizeNullableText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
