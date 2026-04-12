package com.cpt202.backend.dto.notice;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class NoticeAcknowledgeRequest {

    @NotNull
    private Long noticeId;
}
