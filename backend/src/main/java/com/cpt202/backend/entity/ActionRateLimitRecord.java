package com.cpt202.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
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
@Table(
    name = "action_rate_limit_record",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_rate_limit_account_action_window",
            columnNames = {"account_id", "action_type", "target_key", "window_key"}
        )
    }
)
public class ActionRateLimitRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "record_id")
    private Long recordId;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(name = "action_type", nullable = false, length = 80)
    private String actionType;

    @Column(name = "target_key", nullable = false, length = 160)
    private String targetKey;

    @Column(name = "window_key", nullable = false, length = 120)
    private String windowKey;

    @Column(name = "hit_count", nullable = false)
    private Integer hitCount;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
