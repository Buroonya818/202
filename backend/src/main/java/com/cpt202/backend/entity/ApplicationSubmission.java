package com.cpt202.backend.entity;

import com.cpt202.backend.enums.ProjectMemberRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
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
@Table(name = "application_submission")
public class ApplicationSubmission {

    @Id
    @Column(name = "application_id")
    private Long applicationId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "application_id", nullable = false)
    private Application application;

    @Size(max = 1000, message = "闀垮害涓嶈兘瓒呰繃 1000")
    @Column(name = "cover_letter", length = 1000)
    private String coverLetter;

    @Column(name = "selected_resume_url", length = 500)
    private String selectedResumeUrl;

    @Column(name = "selected_resume_label", length = 100)
    private String selectedResumeLabel;

    @Builder.Default
    @Column(name = "group_leader_request", nullable = false)
    private Boolean groupLeaderRequest = false;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "requested_role", nullable = false, length = 20)
    private ProjectMemberRole requestedRole = ProjectMemberRole.MEMBER;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void initializeDefaults() {
        if (groupLeaderRequest == null) {
            groupLeaderRequest = false;
        }
        if (requestedRole == null) {
            requestedRole = ProjectMemberRole.MEMBER;
        }
    }
}
