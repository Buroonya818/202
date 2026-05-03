package com.cpt202.backend.shared.service;

import com.cpt202.backend.entity.ActionRateLimitRecord;
import com.cpt202.backend.repository.ActionRateLimitRecordRepository;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ActionRateLimitService {

    private final ActionRateLimitRecordRepository actionRateLimitRecordRepository;

    public ActionRateLimitService(ActionRateLimitRecordRepository actionRateLimitRecordRepository) {
        this.actionRateLimitRecordRepository = actionRateLimitRecordRepository;
    }

    @Transactional
    public void assertAllowed(Long accountId, String actionType, String targetKey, int limit, int windowSeconds, String message) {
        if (accountId == null) {
            return;
        }
        long bucket = System.currentTimeMillis() / 1000 / windowSeconds;
        String normalizedTarget = targetKey == null || targetKey.isBlank() ? "GLOBAL" : targetKey.trim();
        String windowKey = actionType + ":" + normalizedTarget + ":" + bucket + ":" + windowSeconds;
        ActionRateLimitRecord record = actionRateLimitRecordRepository
            .findByAccountIdAndActionTypeAndTargetKeyAndWindowKey(accountId, actionType, normalizedTarget, windowKey)
            .orElseGet(() -> ActionRateLimitRecord.builder()
                .accountId(accountId)
                .actionType(actionType)
                .targetKey(normalizedTarget)
                .windowKey(windowKey)
                .hitCount(0)
                .expiresAt(LocalDateTime.now().plusSeconds(windowSeconds))
                .build());

        int hits = record.getHitCount() == null ? 0 : record.getHitCount();
        if (hits >= limit) {
            throw new IllegalArgumentException(message);
        }
        record.setHitCount(hits + 1);
        actionRateLimitRecordRepository.save(record);
    }
}
