package com.cpt202.backend.module9.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.admin.EmergencyNoticePublishRequest;
import com.cpt202.backend.dto.admin.EmergencyNoticeResponse;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.EmergencyNotice;
import com.cpt202.backend.enums.NoticeSeverity;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.EmergencyNoticeRepository;
import com.cpt202.backend.shared.service.OperationLogService;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmergencyNoticeService {

    private final EmergencyNoticeRepository emergencyNoticeRepository;
    private final AccountRepository accountRepository;
    private final OperationLogService operationLogService;

    public EmergencyNoticeService(
        EmergencyNoticeRepository emergencyNoticeRepository,
        AccountRepository accountRepository,
        OperationLogService operationLogService
    ) {
        this.emergencyNoticeRepository = emergencyNoticeRepository;
        this.accountRepository = accountRepository;
        this.operationLogService = operationLogService;
    }

    @Transactional
    public Result<EmergencyNoticeResponse> publishNotice(Long accountId, EmergencyNoticePublishRequest request, HttpServletRequest servletRequest) {
        emergencyNoticeRepository.findFirstByActiveTrueOrderByPublishedAtDesc().ifPresent(existing -> {
            existing.setActive(false);
            emergencyNoticeRepository.save(existing);
        });

        EmergencyNotice notice = emergencyNoticeRepository.save(EmergencyNotice.builder()
            .title(request.getTitle().trim())
            .content(request.getContent().trim())
            .severity(request.getSeverity() == null ? NoticeSeverity.CRITICAL : request.getSeverity())
            .publishedByAccountId(accountId)
            .expiresAt(request.getExpiresAt())
            .active(true)
            .build());

        operationLogService.log(accountId, "EMERGENCY_NOTICE_PUBLISHED", String.valueOf(notice.getNoticeId()), "Published emergency notice", true, servletRequest);
        return Result.success("Emergency notice published", toResponse(notice, false));
    }

    @Transactional(readOnly = true)
    public Result<EmergencyNoticeResponse> getActiveNotice(Long accountId) {
        Account account = accountId == null ? null : accountRepository.findById(accountId).orElse(null);
        EmergencyNotice acknowledgedNotice = resolveAcknowledgedNotice(account);
        return emergencyNoticeRepository.findFirstByActiveTrueOrderByPublishedAtDesc()
            .filter(notice -> notice.getExpiresAt() == null || notice.getExpiresAt().isAfter(java.time.LocalDateTime.now()))
            .map(notice -> Result.success("Active notice fetched", toResponse(
                notice,
                isAcknowledged(notice, acknowledgedNotice)
            )))
            .orElseGet(() -> Result.success("No active notice", null));
    }

    @Transactional
    public Result<Void> acknowledgeNotice(Long accountId, Long noticeId, HttpServletRequest request) {
        Account account = accountRepository.findById(accountId).orElseThrow(() -> new IllegalArgumentException("Account not found"));
        EmergencyNotice notice = emergencyNoticeRepository.findById(noticeId).orElseThrow(() -> new IllegalArgumentException("Notice not found"));
        account.setLastAcknowledgedNoticeId(notice.getNoticeId());
        accountRepository.save(account);
        operationLogService.log(accountId, "EMERGENCY_NOTICE_ACKNOWLEDGED", String.valueOf(noticeId), "Acknowledged emergency notice", true, request);
        return Result.success("Emergency notice acknowledged", null);
    }

    @Transactional(readOnly = true)
    public List<EmergencyNoticeResponse> listRecentNotices(Long accountId) {
        Account account = accountId == null ? null : accountRepository.findById(accountId).orElse(null);
        EmergencyNotice acknowledgedNotice = resolveAcknowledgedNotice(account);
        return emergencyNoticeRepository.findTop20ByOrderByPublishedAtDesc().stream()
            .map(notice -> toResponse(
                notice,
                isAcknowledged(notice, acknowledgedNotice)
            ))
            .toList();
    }

    private EmergencyNotice resolveAcknowledgedNotice(Account account) {
        if (account == null || account.getLastAcknowledgedNoticeId() == null) {
            return null;
        }
        return emergencyNoticeRepository.findById(account.getLastAcknowledgedNoticeId()).orElse(null);
    }

    private boolean isAcknowledged(EmergencyNotice notice, EmergencyNotice acknowledgedNotice) {
        if (notice == null || acknowledgedNotice == null) {
            return false;
        }
        if (notice.getNoticeId().equals(acknowledgedNotice.getNoticeId())) {
            return true;
        }
        LocalDateTime publishedAt = notice.getPublishedAt();
        LocalDateTime acknowledgedPublishedAt = acknowledgedNotice.getPublishedAt();
        if (publishedAt == null || acknowledgedPublishedAt == null) {
            return false;
        }
        return !publishedAt.isAfter(acknowledgedPublishedAt);
    }

    private EmergencyNoticeResponse toResponse(EmergencyNotice notice, boolean acknowledged) {
        return EmergencyNoticeResponse.builder()
            .noticeId(notice.getNoticeId())
            .title(notice.getTitle())
            .content(notice.getContent())
            .severity(notice.getSeverity())
            .active(Boolean.TRUE.equals(notice.getActive()))
            .acknowledged(acknowledged)
            .expiresAt(notice.getExpiresAt())
            .publishedAt(notice.getPublishedAt())
            .build();
    }
}
