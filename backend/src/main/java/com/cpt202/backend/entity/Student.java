package com.cpt202.backend.entity;

import com.cpt202.backend.config.JpaConverterJson;
import com.cpt202.backend.enums.StudentGrade;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;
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
@Table(name = "student")
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "student_id")
    private Long studentId;

    @NotBlank(message = "不能为空")
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @NotBlank(message = "不能为空")
    @Column(name = "department", nullable = false, length = 100)
    private String department;

    @Column(name = "major", length = 100)
    private String major;

    @Enumerated(EnumType.STRING)
    @Column(name = "grade", length = 20)
    private StudentGrade grade;

    @Column(name = "student_no", length = 50)
    private String studentNo;

    @Column(name = "contact_address", length = 255)
    private String contactAddress;

    @Lob
    @Convert(converter = JpaConverterJson.class)
    @Column(name = "skills")
    private List<String> skills;

    @Lob
    @Column(name = "avatar_url", columnDefinition = "CLOB")
    private String avatarUrl;

    @Size(max = 500, message = "Length must be at most 500")
    @Column(name = "profile_summary", length = 500)
    private String profileSummary;

    @Lob
    @Convert(converter = JpaConverterJson.class)
    @Size(max = 10, message = "At most 10 resume items")
    @Column(name = "resume_links")
    private List<String> resumeLinks;

    @Lob
    @Convert(converter = JpaConverterJson.class)
    @Column(name = "resume_metadata")
    private List<Map<String, Object>> resumeMetadata;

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
