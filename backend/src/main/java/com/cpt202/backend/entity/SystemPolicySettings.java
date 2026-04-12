package com.cpt202.backend.entity;

import com.cpt202.backend.enums.RecommendationPolicy;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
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
@Table(name = "system_policy_settings")
public class SystemPolicySettings {

    @Id
    @Column(name = "settings_id")
    private Long settingsId;

    @Builder.Default
    @Column(name = "blind_recruiting", nullable = false)
    private Boolean blindRecruiting = false;

    @Builder.Default
    @Column(name = "second_round_enabled", nullable = false)
    private Boolean secondRoundEnabled = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "recommendation_policy", nullable = false, length = 50)
    private RecommendationPolicy recommendationPolicy;

    @Column(name = "second_round_initialized_at")
    private LocalDateTime secondRoundInitializedAt;

    @Builder.Default
    @Column(name = "student_population_target", nullable = false)
    private Integer studentPopulationTarget = 4000;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void initializeDefaults() {
        if (settingsId == null) {
            settingsId = 1L;
        }
        if (recommendationPolicy == null) {
            recommendationPolicy = RecommendationPolicy.DEFAULT;
        }
        if (blindRecruiting == null) {
            blindRecruiting = false;
        }
        if (secondRoundEnabled == null) {
            secondRoundEnabled = false;
        }
        if (studentPopulationTarget == null || studentPopulationTarget < 1) {
            studentPopulationTarget = 4000;
        }
    }
}
