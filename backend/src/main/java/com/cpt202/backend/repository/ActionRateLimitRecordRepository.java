package com.cpt202.backend.repository;

import com.cpt202.backend.entity.ActionRateLimitRecord;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ActionRateLimitRecordRepository extends JpaRepository<ActionRateLimitRecord, Long> {

    Optional<ActionRateLimitRecord> findByAccountIdAndActionTypeAndTargetKeyAndWindowKey(
        Long accountId,
        String actionType,
        String targetKey,
        String windowKey
    );
}
