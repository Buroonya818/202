package com.cpt202.backend.repository;

import com.cpt202.backend.entity.Application;
import com.cpt202.backend.enums.ApplicationStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    boolean existsByStudentStudentIdAndProjectProjectCode(Long studentId, String projectCode);

    List<Application> findByStudentStudentId(Long studentId);

    List<Application> findByProjectProjectCode(String projectCode);

    List<Application> findByTeacherTeacherId(Long teacherId);

    List<Application> findByStatus(ApplicationStatus status);
}
