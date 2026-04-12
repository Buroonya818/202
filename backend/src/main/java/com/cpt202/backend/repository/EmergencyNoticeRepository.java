package com.cpt202.backend.repository;

import com.cpt202.backend.entity.EmergencyNotice;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmergencyNoticeRepository extends JpaRepository<EmergencyNotice, Long> {

    Optional<EmergencyNotice> findFirstByActiveTrueOrderByPublishedAtDesc();

    List<EmergencyNotice> findTop20ByOrderByPublishedAtDesc();
}
