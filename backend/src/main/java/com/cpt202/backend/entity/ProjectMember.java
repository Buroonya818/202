package com.cpt202.backend.entity;

import com.cpt202.backend.enums.ProjectMemberRole;
import com.cpt202.backend.enums.ProjectMemberStatus;
import jakarta.persistence.Column;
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
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(
    name = "project_member",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_project_member_student_project",
            columnNames = {"student_id", "project_code"}
        )
    }
)
public class ProjectMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "member_id")
    private Long memberId;

    @Column(name = "join_time", nullable = false)
    private LocalDateTime joinTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private ProjectMemberRole role;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ProjectMemberStatus status;

    @Column(name = "termination_reason", length = 1000)
    private String terminationReason;

    @Column(name = "teacher_feedback", length = 1000)
    private String teacherFeedback;

    @Min(value = 1, message = "绩效分数最小为1")
    @Max(value = 5, message = "绩效分数最大为5")
    @Column(name = "performance_score")
    private Integer performanceScore;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_code", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @PrePersist
    public void initializeDefaults() {
        if (joinTime == null) {
            joinTime = LocalDateTime.now();
        }
        if (role == null) {
            role = ProjectMemberRole.MEMBER;
        }
        if (status == null) {
            status = ProjectMemberStatus.ACTIVE;
        }
    }
}
