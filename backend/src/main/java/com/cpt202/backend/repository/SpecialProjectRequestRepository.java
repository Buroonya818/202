package com.cpt202.backend.repository;

import com.cpt202.backend.entity.SpecialProjectRequest;
import com.cpt202.backend.enums.SpecialRequestStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpecialProjectRequestRepository extends JpaRepository<SpecialProjectRequest, Long> {

    List<SpecialProjectRequest> findByStudentStudentIdOrderByCreatedAtDesc(Long studentId);

    List<SpecialProjectRequest> findByStatusOrderByCreatedAtDesc(SpecialRequestStatus status);

    List<SpecialProjectRequest> findTop100ByOrderByCreatedAtDesc();
}
