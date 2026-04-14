package com.cpt202.backend.entity;

import com.cpt202.backend.config.JpaConverterJson;
import com.cpt202.backend.enums.ProjectStatus;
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
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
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
@Table(name = "project")
public class Project {

    @Id
    @Column(name = "project_code", length = 14)
    private String projectCode;

    @NotBlank(message = "不能为空")
    @Size(max = 100, message = "Length must be at most 100")
    @Column(name = "title", nullable = false, length = 100)
    private String title;

    @Size(max = 2000, message = "Length must be at most 2000")
    @Column(name = "description", length = 2000)
    private String description;

    @Column(name = "keywords", length = 1000)
    private String keywords;

    @Column(name = "topic_area", length = 100)
    private String topicArea;

    @Column(name = "cycle_code", length = 50)
    private String cycleCode;

    @Lob
    @Convert(converter = JpaConverterJson.class)
    @Column(name = "required_skills")
    private List<String> requiredSkills;

    @NotNull(message = "不能为空")
    @Min(value = 1, message = "Capacity must be positive")
    @Column(name = "capacity", nullable = false)
    private Integer capacity;

    @Builder.Default
    @Min(value = 0, message = "Current members cannot be negative")
    @Column(name = "current_members", nullable = false)
    private Integer currentMembers = 0;

    @Min(value = 0, message = "RA positions cannot be negative")
    @Column(name = "ra_positions")
    private Integer raPositions;

    @Lob
    @Convert(converter = JpaConverterJson.class)
    @Column(name = "tags")
    private List<String> tags;

    @Column(name = "poster_url", length = 500)
    private String posterUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ProjectStatus status;

    @Builder.Default
    @Column(name = "second_round_requested", nullable = false)
    private Boolean secondRoundRequested = false;

    @Column(name = "second_round_requested_at")
    private LocalDateTime secondRoundRequestedAt;

    @Column(name = "delegated_reviewer_account_id")
    private Long delegatedReviewerAccountId;

    @Column(name = "academic_year")
    private Integer academicYear;

    @Column(name = "final_outcome_pdf", length = 500)
    private String finalOutcomePdf;

    @Builder.Default
    @Min(value = 0, message = "Likes count cannot be negative")
    @Column(name = "likes_count", nullable = false)
    private Integer likesCount = 0;

    @Builder.Default
    @Column(name = "is_excellent", nullable = false)
    private Boolean isExcellent = false;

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
    public void ensureProjectCode() {
        if (projectCode == null || projectCode.isBlank()) {
            String compact = UUID.randomUUID().toString().replace("-", "").toUpperCase();
            projectCode = "PROJ-" + compact.substring(0, 4) + "-" + compact.substring(4, 8);
        }
        if (status == null) {
            status = ProjectStatus.AVAILABLE;
        }
        if (secondRoundRequested == null) {
            secondRoundRequested = false;
        }
        if (cycleCode == null || cycleCode.isBlank()) {
            cycleCode = "2026-Spring";
        }
        if (likesCount == null) {
            likesCount = 0;
        }
        if (isExcellent == null) {
            isExcellent = false;
        }
    }
}
