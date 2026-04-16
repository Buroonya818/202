package com.cpt202.backend.dto.auth;

import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.PreferredLanguage;
import com.cpt202.backend.enums.StudentGrade;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserInfoResponseDTO {

    private Long accountId;
    private String username;
    private String email;
    private String phone;
    private AccountIdentity identity;
    private Boolean isActive;
    private PreferredLanguage preferredLanguage;

    private Long studentId;
    private Long teacherId;
    private String name;
    private String department;
    private String major;
    private StudentGrade grade;
    private String studentNo;
    private String contactAddress;
    private List<String> skills;
    private String avatarUrl;
    private String profileSummary;
    private List<String> resumeLinks;
    private List<Map<String, Object>> resumeMetadata;
    private String resumeUrl;
    private Map<String, Object> privacySettings;
}
