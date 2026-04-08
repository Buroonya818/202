package com.cpt202.backend.entity;

import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.QaPostStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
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
@Table(name = "qa_post")
public class QaPost {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "post_id")
    private Long postId;

    @Column(name = "author_account_id")
    private Long authorAccountId;

    @Column(name = "author_display_name", nullable = false, length = 100)
    private String authorDisplayName;

    @Enumerated(EnumType.STRING)
    @Column(name = "author_identity", nullable = false, length = 20)
    private AccountIdentity authorIdentity;

    @Column(name = "title", nullable = false, length = 150)
    private String title;

    @Lob
    @Column(name = "content", nullable = false)
    private String content;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private QaPostStatus status = QaPostStatus.ACTIVE;

    @Builder.Default
    @Column(name = "report_count", nullable = false)
    private Integer reportCount = 0;

    @Builder.Default
    @Column(name = "masked", nullable = false)
    private Boolean masked = false;

    @Column(name = "last_report_reason", length = 500)
    private String lastReportReason;

    @Column(name = "admin_note", length = 1000)
    private String adminNote;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void initializeDefaults() {
        if (status == null) {
            status = QaPostStatus.ACTIVE;
        }
        if (reportCount == null) {
            reportCount = 0;
        }
        if (masked == null) {
            masked = false;
        }
    }
}
