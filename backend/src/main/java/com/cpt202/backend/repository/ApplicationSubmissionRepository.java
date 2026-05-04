package com.cpt202.backend.repository;

import com.cpt202.backend.entity.ApplicationSubmission;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationSubmissionRepository extends JpaRepository<ApplicationSubmission, Long> {
}
