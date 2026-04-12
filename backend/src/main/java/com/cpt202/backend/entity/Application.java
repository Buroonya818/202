package com.cpt202.backend.entity;

import com.cpt202.backend.config.JpaConverterJson;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ProjectMemberRole;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(
    name = "application",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_application_student_project",
            columnNames = {"student_id", "project_code"}
        )
    }
)
public class Application {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "application_id")
    private Long applicationId;

    @Column(name = "apply_time", nullable = false)
    private LocalDateTime applyTime;

    @Builder.Default
    @Column(name = "is_group_leader_request", nullable = false)
    private Boolean isGroupLeaderRequest = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ApplicationStatus status;

    @Size(max = 1000, message = "长度不能超过 1000")
    @Column(name = "cover_letter", length = 1000)
    private String coverLetter;

    @Column(name = "selected_resume_url", length = 500)
    private String selectedResumeUrl;

    @Column(name = "selected_resume_ref", length = 255)
    private String selectedResumeRef;

    @Column(name = "selected_resume_label", length = 100)
    private String selectedResumeLabel;

    @Column(name = "motivation", length = 2000)
    private String motivation;

    @Column(name = "note", length = 1000)
    private String note;

    @Column(name = "withdrawn_at")
    private LocalDateTime withdrawnAt;

    // Stores teacher-provided candidate interview slots in ISO date-time text.
    @Convert(converter = JpaConverterJson.class)
    @Column(name = "interview_slots")
    private List<String> interviewSlots;

    @Column(name = "selected_interview_slot", length = 50)
    private String selectedInterviewSlot;

    @Column(name = "interview_accepted")
    private Boolean interviewAccepted;

    @Column(name = "offer_expire_at")
    private LocalDateTime offerExpireAt;

    @Column(name = "waiting_rank")
    private Integer waitingRank;

    @Enumerated(EnumType.STRING)
    @Column(name = "assigned_role", length = 20)
    private ProjectMemberRole assignedRole;

    @Builder.Default
    @Column(name = "second_round_application", nullable = false)
    private Boolean secondRoundApplication = false;

    @Builder.Default
    @Column(name = "special_approval", nullable = false)
    private Boolean specialApproval = false;

    @Column(name = "special_request_id")
    private Long specialRequestId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_code", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", nullable = false)
    private Teacher teacher;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @PrePersist
    public void initializeDefaults() {
        if (applyTime == null) {
            applyTime = LocalDateTime.now();
        }
        if (status == null) {
            status = ApplicationStatus.PENDING;
        }
        if (assignedRole == null) {
            assignedRole = ProjectMemberRole.MEMBER;
        }
        if (secondRoundApplication == null) {
            secondRoundApplication = false;
        }
        if (specialApproval == null) {
            specialApproval = false;
        }
    }
}
