package com.cpt202.backend.repository;

import com.cpt202.backend.entity.OperationLog;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OperationLogRepository extends JpaRepository<OperationLog, Long> {

    List<OperationLog> findTop100ByOrderByCreatedAtDesc();

    List<OperationLog> findTop300ByOrderByCreatedAtDesc();
}
