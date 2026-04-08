package com.cpt202.backend.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.qa.QaPostRequest;
import com.cpt202.backend.dto.qa.QaPostResponse;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.QaPost;
import com.cpt202.backend.enums.QaPostStatus;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.QaPostRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QaService {

    private final QaPostRepository qaPostRepository;
    private final AccountRepository accountRepository;

    public QaService(QaPostRepository qaPostRepository, AccountRepository accountRepository) {
        this.qaPostRepository = qaPostRepository;
        this.accountRepository = accountRepository;
    }

    @Transactional(readOnly = true)
    public Result<List<QaPostResponse>> listPublicPosts() {
        List<QaPostResponse> posts = qaPostRepository.findByStatusOrderByUpdatedAtDesc(QaPostStatus.ACTIVE)
            .stream()
            .map(this::toResponse)
            .toList();
        return Result.success("Q&A posts fetched", posts);
    }

    @Transactional
    public Result<QaPostResponse> createPost(Long accountId, QaPostRequest request) {
        Account account = accountRepository.findById(accountId).orElseThrow(() -> new IllegalArgumentException("Account not found"));
        String displayName = account.getUsername();
        if (account.getStudent() != null) {
            displayName = account.getStudent().getName();
        } else if (account.getTeacher() != null) {
            displayName = account.getTeacher().getName();
        }

        QaPost post = QaPost.builder()
            .authorAccountId(accountId)
            .authorDisplayName(displayName)
            .authorIdentity(account.getIdentity())
            .title(request.getTitle().trim())
            .content(request.getContent().trim())
            .status(QaPostStatus.ACTIVE)
            .masked(false)
            .reportCount(0)
            .build();
        qaPostRepository.save(post);
        return Result.success("Q&A post created", toResponse(post));
    }

    @Transactional
    public Result<Void> reportPost(Long postId, String reason) {
        QaPost post = qaPostRepository.findById(postId).orElseThrow(() -> new IllegalArgumentException("Post not found"));
        post.setReportCount((post.getReportCount() == null ? 0 : post.getReportCount()) + 1);
        post.setMasked(true);
        post.setStatus(QaPostStatus.MASKED);
        post.setLastReportReason(reason);
        qaPostRepository.save(post);
        return Result.success("Reported post was masked and moved to audit queue", null);
    }

    private QaPostResponse toResponse(QaPost post) {
        return QaPostResponse.builder()
            .postId(post.getPostId())
            .title(post.getTitle())
            .content(post.getContent())
            .authorDisplayName(post.getAuthorDisplayName())
            .authorIdentity(post.getAuthorIdentity())
            .status(post.getStatus())
            .masked(Boolean.TRUE.equals(post.getMasked()))
            .reportCount(post.getReportCount() == null ? 0 : post.getReportCount())
            .createdAt(post.getCreatedAt())
            .updatedAt(post.getUpdatedAt())
            .build();
    }
}
