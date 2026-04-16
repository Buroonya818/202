package com.cpt202.backend.entity;

import com.cpt202.backend.config.JpaConverterJson;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.PreferredLanguage;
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
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDateTime;
import java.util.Map;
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
    name = "account",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_account_username", columnNames = "username"),
        @UniqueConstraint(name = "uk_account_email", columnNames = "email")
    }
)
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "account_id")
    private Long accountId;

    @NotBlank(message = "不能为空")
    @Column(name = "username", nullable = false, length = 50)
    private String username;

    @NotBlank(message = "不能为空")
    @Column(name = "password", nullable = false, length = 255)
    private String password;

    @Pattern(
        regexp = "^\\+?[0-9\\-()\\s]{7,20}$",
        message = "Invalid phone number format"
    )
    @Column(name = "phone", length = 50)
    private String phone;

    @Email(message = "Invalid email format")
    @Column(name = "email", length = 255)
    private String email;

    @Column(name = "password_hint_keyword", length = 255)
    private String passwordHintKeyword;

    @Builder.Default
    @Column(name = "failed_login_attempts", nullable = false)
    private Integer failedLoginAttempts = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "identity", nullable = false, length = 20)
    private AccountIdentity identity;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id")
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id")
    private Teacher teacher;

    @Lob
    @Convert(converter = JpaConverterJson.class)
    @Column(name = "security_questions")
    private Map<String, String> securityQuestions;

    @Builder.Default
    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "preferred_language", nullable = false, length = 20)
    private PreferredLanguage preferredLanguage = PreferredLanguage.ENGLISH;

    @Column(name = "last_acknowledged_notice_id")
    private Long lastAcknowledgedNoticeId;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @AssertTrue(message = "identity does not match linked entity")
    public boolean isIdentityRelationValid() {
        if (identity == null) {
            return true;
        }
        return switch (identity) {
            case STUDENT -> student != null && teacher == null;
            case TEACHER -> teacher != null && student == null;
            case ADMIN -> student == null && teacher == null;
        };
    }
}
