package com.cpt202.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "project_question")
public class ProjectQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "question_id")
    private Long questionId;

    @Column(name = "project_code", nullable = false, length = 14)
    private String projectCode;

    @Column(name = "student_account_id", nullable = false)
    private Long studentAccountId;

    @Column(name = "student_name", nullable = false, length = 100)
    private String studentName;

    @Column(name = "question", nullable = false, length = 2000)
    private String question;

    @Column(name = "answer", length = 4000)
    private String answer;

    @Column(name = "teacher_name", length = 100)
    private String teacherName;

    @Builder.Default
    @Column(name = "hidden", nullable = false, columnDefinition = "boolean default false")
    private Boolean hidden = false;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "answered_at")
    private LocalDateTime answeredAt;

    @PrePersist
    public void ensureDefaults() {
        if (hidden == null) {
            hidden = false;
        }
    }
}
