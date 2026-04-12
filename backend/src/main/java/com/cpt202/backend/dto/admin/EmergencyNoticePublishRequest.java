package com.cpt202.backend.dto.admin;

import com.cpt202.backend.enums.NoticeSeverity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class EmergencyNoticePublishRequest {

    @NotBlank
    @Size(max = 160)
    private String title;

    @NotBlank
    @Size(max = 4000)
    private String content;

    private NoticeSeverity severity;

    private LocalDateTime expiresAt;
}
