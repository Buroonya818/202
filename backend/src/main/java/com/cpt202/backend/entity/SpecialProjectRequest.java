package com.cpt202.backend.entity;

import com.cpt202.backend.enums.SpecialRequestStatus;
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
import jakarta.persistence.Table;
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
@Table(name = "special_project_request")
public class SpecialProjectRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "special_request_id")
    private Long specialRequestId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_code", nullable = false)
    private Project project;

    @Column(name = "selected_resume_url", nullable = false, length = 500)
    private String selectedResumeUrl;

    @Column(name = "reason_text", nullable = false, length = 4000)
    private String reasonText;

    @Column(name = "evidence_image_data_url", length = 200000)
    private String evidenceImageDataUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private SpecialRequestStatus status;

    @Column(name = "admin_decision_note", length = 2000)
    private String adminDecisionNote;

    @Column(name = "decided_by_account_id")
    private Long decidedByAccountId;

    @Column(name = "decided_at")
    private LocalDateTime decidedAt;

    @Column(name = "created_application_id")
    private Long createdApplicationId;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
