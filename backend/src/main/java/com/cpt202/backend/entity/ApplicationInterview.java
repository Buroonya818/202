package com.cpt202.backend.entity;

import com.cpt202.backend.config.JpaConverterJson;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.List;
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
@Table(name = "application_interview")
public class ApplicationInterview {

    @Id
    @Column(name = "application_id")
    private Long applicationId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "application_id", nullable = false)
    private Application application;

    @Convert(converter = JpaConverterJson.class)
    @Column(name = "interview_slots", length = 1000)
    private List<String> interviewSlots;

    @Column(name = "selected_interview_slot", length = 50)
    private String selectedInterviewSlot;

    @Column(name = "interview_accepted")
    private Boolean interviewAccepted;

    @Column(name = "interview_mode", length = 20)
    private String interviewMode;

    @Column(name = "interview_location_or_link", length = 500)
    private String interviewLocationOrLink;

    @Column(name = "invited_at")
    private LocalDateTime invitedAt;

    @Column(name = "responded_at")
    private LocalDateTime respondedAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
