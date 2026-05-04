package com.cpt202.backend.entity;

import com.cpt202.backend.enums.ProjectClosureStatus;
import com.cpt202.backend.enums.PosterPublicationState;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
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

    // Current outcome model: one shared poster plus one 300-character summary lives here.
    @Column(name = "poster_url", length = 500)
    private String posterUrl;

    @Column(name = "poster_original_filename", length = 255)
    private String posterOriginalFilename;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "poster_updated_by_account_id")
    private Account posterUpdatedBy;

    @Column(name = "poster_updated_at")
    private LocalDateTime posterUpdatedAt;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "poster_publication_state", nullable = false, length = 20)
    private PosterPublicationState posterPublicationState = PosterPublicationState.UNDECIDED;

    @Column(name = "project_summary", length = 300)
    private String projectSummary;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "summary_updated_by_account_id")
    private Account summaryUpdatedBy;

    @Column(name = "summary_updated_at")
    private LocalDateTime summaryUpdatedAt;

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
        if (posterPublicationState == null) {
            posterPublicationState = PosterPublicationState.UNDECIDED;
        }
    }
}
