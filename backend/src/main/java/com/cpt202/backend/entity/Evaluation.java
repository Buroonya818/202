package com.cpt202.backend.entity;

import com.cpt202.backend.config.JpaConverterJson;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "evaluation")
public class Evaluation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "evaluation_id")
    private Long evaluationId;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false, unique = true)
    private ProjectMember projectMember;

    @Column(name = "student_rating")
    private Integer studentRating;

    @Column(name = "student_review", length = 2000)
    private String studentReview;

    @Column(name = "teacher_advice", length = 2000)
    private String teacherAdvice;

    @Lob
    @Convert(converter = JpaConverterJson.class)
    @Column(name = "student_survey")
    private Map<String, Object> studentSurvey;

    @Lob
    @Convert(converter = JpaConverterJson.class)
    @Column(name = "teacher_survey")
    private Map<String, Object> teacherSurvey;

    @Builder.Default
    @Column(name = "is_student_evaluated", nullable = false)
    private Boolean isStudentEvaluated = false;

    @Builder.Default
    @Column(name = "is_teacher_evaluated", nullable = false)
    private Boolean isTeacherEvaluated = false;

    @PrePersist
    public void ensureDefaults() {
        if (isStudentEvaluated == null) {
            isStudentEvaluated = false;
        }
        if (isTeacherEvaluated == null) {
            isTeacherEvaluated = false;
        }
    }
}
