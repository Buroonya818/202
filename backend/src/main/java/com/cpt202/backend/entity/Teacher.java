package com.cpt202.backend.entity;

import com.cpt202.backend.config.JpaConverterJson;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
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
@Table(name = "teacher")
public class Teacher {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "teacher_id")
    private Long teacherId;

    @NotBlank(message = "不能为空")
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "department", length = 100)
    private String department;

    @Lob
    @Column(name = "avatar_url", columnDefinition = "CLOB")
    private String avatarUrl;

    @Size(max = 1000, message = "Length must be at most 1000")
    @Column(name = "profile_summary", length = 1000)
    private String profileSummary;

    @Column(name = "resume_url", length = 500)
    private String resumeUrl;

    @Pattern(
        regexp = "^\\+?[0-9\\-()\\s]{7,20}$",
        message = "Invalid phone number format"
    )
    @Column(name = "phone", length = 50)
    private String phone;

    @Email(message = "Invalid email format")
    @Column(name = "email", length = 255)
    private String email;

    @Lob
    @Convert(converter = JpaConverterJson.class)
    @Column(name = "privacy_settings")
    private Map<String, Object> privacySettings;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;
}
