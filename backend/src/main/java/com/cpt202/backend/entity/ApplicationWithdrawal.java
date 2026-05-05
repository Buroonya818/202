package com.cpt202.backend.entity;

import com.cpt202.backend.enums.ApplicationWithdrawalReason;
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
@Table(name = "application_withdrawal")
public class ApplicationWithdrawal {

    @Id
    @Column(name = "application_id")
    private Long applicationId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "application_id", nullable = false)
    private Application application;

    @Column(name = "withdrawn_at", nullable = false)
    private LocalDateTime withdrawnAt;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "withdrawn_reason", nullable = false, length = 50)
    private ApplicationWithdrawalReason withdrawnReason = ApplicationWithdrawalReason.STUDENT_WITHDRAWN;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void initializeDefaults() {
        if (withdrawnAt == null) {
            withdrawnAt = LocalDateTime.now();
        }
        if (withdrawnReason == null) {
            withdrawnReason = ApplicationWithdrawalReason.STUDENT_WITHDRAWN;
        }
    }
}
