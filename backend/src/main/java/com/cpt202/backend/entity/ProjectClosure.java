package com.cpt202.backend.entity;

import com.cpt202.backend.config.JpaConverterJson;
import com.cpt202.backend.enums.ProjectClosureStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UpdateTimestamp;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "project_closure")
public class ProjectClosure {

    @Id
    @Column(name = "project_code", length = 14)
    private String projectCode;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "project_code")
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "final_work_artifact_id")
    private ProjectArtifact finalWorkArtifact;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "final_poster_artifact_id")
    private ProjectArtifact finalPosterArtifact;

    @Column(name = "poster_publish_decision")
    private Boolean posterPublishDecision;

    @Builder.Default
    @Column(name = "poster_published", nullable = false)
    private Boolean posterPublished = false;

    @Lob
    @Convert(converter = JpaConverterJson.class)
    @Column(name = "teacher_survey")
    private Map<String, Object> teacherSurvey;

    @Enumerated(EnumType.STRING)
    @Column(name = "closure_status", nullable = false, length = 30)
    private ProjectClosureStatus closureStatus;

    @Column(name = "evaluation_opened_at")
    private LocalDateTime evaluationOpenedAt;

    @Column(name = "finalized_at")
    private LocalDateTime finalizedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "finalized_by_account_id")
    private Account finalizedBy;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void ensureDefaults() {
        if (closureStatus == null) {
            closureStatus = ProjectClosureStatus.OPEN;
        }
        if (posterPublished == null) {
            posterPublished = false;
        }
    }
}
