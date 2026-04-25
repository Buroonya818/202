package com.cpt202.backend.dto.auth;

import com.cpt202.backend.enums.PreferredLanguage;
import com.cpt202.backend.enums.StudentGrade;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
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
public class ProfileUpdateRequestDTO {
    private String name;
    private String department;
    private String major;
    private StudentGrade grade;
    private String profileSummary;
    private String avatarUrl;
    private Boolean removeAvatar;
    private String studentNo;
    private String contactAddress;
    private List<String> skills;
    private List<String> resumeLinks;
    private List<Map<String, Object>> resumeMetadata;

    @Pattern(
        regexp = "^\\+?[0-9\\-()\\s]{7,20}$",
        message = "Invalid phone number format"
    )
    private String phone;

    @Email(message = "Invalid email format")
    private String email;

    private PreferredLanguage preferredLanguage;
}
