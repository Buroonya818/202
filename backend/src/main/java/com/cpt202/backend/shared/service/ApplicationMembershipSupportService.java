package com.cpt202.backend.shared.service;

import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.ApplicationSubmission;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectMember;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ProjectMemberRole;
import com.cpt202.backend.enums.ProjectMemberStatus;
import com.cpt202.backend.repository.ApplicationInterviewRepository;
import com.cpt202.backend.repository.ApplicationOfferRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.ApplicationSubmissionRepository;
import com.cpt202.backend.repository.ProjectMemberRepository;
import com.cpt202.backend.repository.ProjectRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class ApplicationMembershipSupportService {

    private final ApplicationRepository applicationRepository;
    private final ApplicationInterviewRepository applicationInterviewRepository;
    private final ApplicationOfferRepository applicationOfferRepository;
    private final ApplicationSubmissionRepository applicationSubmissionRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;

    public ApplicationMembershipSupportService(
        ApplicationRepository applicationRepository,
        ApplicationInterviewRepository applicationInterviewRepository,
        ApplicationOfferRepository applicationOfferRepository,
        ApplicationSubmissionRepository applicationSubmissionRepository,
        ProjectRepository projectRepository,
        ProjectMemberRepository projectMemberRepository
    ) {
        this.applicationRepository = applicationRepository;
        this.applicationInterviewRepository = applicationInterviewRepository;
        this.applicationOfferRepository = applicationOfferRepository;
        this.applicationSubmissionRepository = applicationSubmissionRepository;
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
    }

    public void acceptApplicationIntoMembership(Application application) {
        createOrUpdateMember(application);
        rejectOtherApplications(application.getStudent().getStudentId(), application.getApplicationId());
        syncProjectMemberCount(application.getProject().getProjectCode());
    }

    public void rejectOtherApplications(Long studentId, Long acceptedApplicationId) {
        List<Application> applications = applicationRepository.findByStudentStudentId(studentId);
        for (Application application : applications) {
            if (Objects.equals(application.getApplicationId(), acceptedApplicationId)) {
                continue;
            }
            if (!Set.of(ApplicationStatus.ACCEPTED, ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN).contains(application.getStatus())) {
                application.setStatus(ApplicationStatus.REJECTED);
                applicationOfferRepository.findById(application.getApplicationId())
                    .ifPresent(applicationOfferRepository::delete);
                applicationInterviewRepository.findById(application.getApplicationId())
                    .ifPresent(applicationInterviewRepository::delete);
            }
        }
        applicationRepository.saveAll(applications);
    }

    public void createOrUpdateMember(Application application) {
        Optional<ProjectMember> existingMember = projectMemberRepository.findByStudentStudentId(application.getStudent().getStudentId()).stream()
            .filter(member -> member.getProject().getProjectCode().equals(application.getProject().getProjectCode()))
            .findFirst();

        ProjectMember member = existingMember.orElseGet(() -> ProjectMember.builder()
            .project(application.getProject())
            .student(application.getStudent())
            .joinTime(LocalDateTime.now())
            .build());
        ApplicationSubmission submission = applicationSubmissionRepository.findById(application.getApplicationId()).orElse(null);
        ProjectMemberRole requestedRole = submission == null ? null : submission.getRequestedRole();
        member.setRole(requestedRole == null ? ProjectMemberRole.MEMBER : requestedRole);
        member.setStatus(ProjectMemberStatus.ACTIVE);
        member.setTerminationReason(null);
        member.setTeacherFeedback(null);
        projectMemberRepository.save(member);
    }

    public void syncProjectMemberCount(String projectCode) {
        Project project = projectRepository.findById(projectCode).orElseThrow();
        project.setCurrentMembers(projectMemberRepository.findByProjectProjectCode(projectCode).size());
        projectRepository.save(project);
    }
}
