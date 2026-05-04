package com.cpt202.backend.entity;

import com.cpt202.backend.config.JpaConverterJson;
import com.cpt202.backend.enums.ApplicationRound;
import com.cpt202.backend.enums.ApplicationStatus;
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
import jakarta.persistence.Version;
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
@Table(name = "application")
public class Application {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "application_id")
    private Long applicationId;

    @Column(name = "apply_time", nullable = false)
    private LocalDateTime applyTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ApplicationStatus status;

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

    @Column(name = "interview_mode", length = 20)
    private String interviewMode;

    @Column(name = "interview_location_or_link", length = 500)
    private String interviewLocationOrLink;

    @Column(name = "offer_expire_at")
    private LocalDateTime offerExpireAt;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "application_round", nullable = false, length = 20)
    private ApplicationRound applicationRound = ApplicationRound.NORMAL;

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
        if (applicationRound == null) {
            applicationRound = ApplicationRound.NORMAL;
        }
    }
}
