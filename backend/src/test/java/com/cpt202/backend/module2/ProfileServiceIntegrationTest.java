package com.cpt202.backend.module2;

import com.cpt202.backend.dto.auth.ProfileUpdateRequestDTO;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.PreferredLanguage;
import com.cpt202.backend.module2.service.ProfileService;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.repository.TeacherRepository;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
@DisplayName("ProfileService Integration Tests")
class ProfileServiceIntegrationTest {

    @Autowired
    private ProfileService profileService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    private Account studentAccount;
    private Account teacherAccount;

    @BeforeEach
    void setUp() {
        Student student = studentRepository.save(Student.builder()
            .name("Test Student")
            .department("UNASSIGNED")
            .build());

        studentAccount = accountRepository.save(Account.builder()
            .username("student1")
            .password(passwordEncoder.encode("Password123"))
            .email("student@example.com")
            .phone("1234567890")
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .isActive(true)
            .preferredLanguage(PreferredLanguage.ENGLISH)
            .build());

        Teacher teacher = teacherRepository.save(Teacher.builder()
            .name("Test Teacher")
            .department("UNASSIGNED")
            .build());

        teacherAccount = accountRepository.save(Account.builder()
            .username("teacher1")
            .password(passwordEncoder.encode("Password123"))
            .email("teacher@example.com")
            .identity(AccountIdentity.TEACHER)
            .teacher(teacher)
            .isActive(true)
            .preferredLanguage(PreferredLanguage.ENGLISH)
            .build());
    }

    @Test
    @DisplayName("应该成功获取学生当前用户信息")
    void shouldGetCurrentUserInfoForStudent() {
        var result = profileService.getCurrentUserInfo(studentAccount.getAccountId());

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
        assertThat(result.getData().getUsername()).isEqualTo("student1");
        assertThat(result.getData().getEmail()).isEqualTo("student@example.com");
        assertThat(result.getData().getIdentity()).isEqualTo(AccountIdentity.STUDENT);
        assertThat(result.getData().getStudentId()).isNotNull();
        assertThat(result.getData().getName()).isEqualTo("Test Student");
    }

    @Test
    @DisplayName("应该成功获取教师当前用户信息")
    void shouldGetCurrentUserInfoForTeacher() {
        var result = profileService.getCurrentUserInfo(teacherAccount.getAccountId());

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData()).isNotNull();
        assertThat(result.getData().getUsername()).isEqualTo("teacher1");
        assertThat(result.getData().getIdentity()).isEqualTo(AccountIdentity.TEACHER);
        assertThat(result.getData().getTeacherId()).isNotNull();
        assertThat(result.getData().getName()).isEqualTo("Test Teacher");
    }

    @Test
    @DisplayName("不存在的账号应返回404")
    void shouldReturnNotFoundForNonexistentAccount() {
        var result = profileService.getCurrentUserInfo(99999L);

        assertThat(result.getCode()).isEqualTo(404);
        assertThat(result.getMessage()).isEqualTo("Account not found");
    }

    @Test
    @DisplayName("应该成功更新学生profile")
    void shouldUpdateStudentProfile() {
        ProfileUpdateRequestDTO request = new ProfileUpdateRequestDTO();
        request.setName("Updated Student");
        request.setDepartment("Computer Science");
        request.setMajor("AI");
        request.setProfileSummary("My summary");
        request.setEmail("newemail@example.com");
        request.setPhone("9876543210");

        var result = profileService.updateProfile(studentAccount.getAccountId(), request, null);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData().getName()).isEqualTo("Updated Student");
        assertThat(result.getData().getEmail()).isEqualTo("newemail@example.com");

        Account updated = accountRepository.findById(studentAccount.getAccountId()).orElseThrow();
        assertThat(updated.getStudent().getDepartment()).isEqualTo("Computer Science");
    }

    @Test
    @DisplayName("重复邮箱应返回400")
    void shouldRejectDuplicateEmail() {
        ProfileUpdateRequestDTO request = new ProfileUpdateRequestDTO();
        request.setEmail(teacherAccount.getEmail());

        var result = profileService.updateProfile(studentAccount.getAccountId(), request, null);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).isEqualTo("Email already exists");
    }

    @Test
    @DisplayName("重复电话号应返回400")
    void shouldRejectDuplicatePhone() {
        ProfileUpdateRequestDTO request = new ProfileUpdateRequestDTO();
        request.setPhone("1111111111");

        teacherAccount.setPhone("1111111111");
        accountRepository.save(teacherAccount);

        request.setPhone(teacherAccount.getPhone());

        var result = profileService.updateProfile(studentAccount.getAccountId(), request, null);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).isEqualTo("Phone already exists");
    }

    @Test
    @DisplayName("应该成功更新教师profile")
    void shouldUpdateTeacherProfile() {
        ProfileUpdateRequestDTO request = new ProfileUpdateRequestDTO();
        request.setName("Updated Teacher");
        request.setDepartment("Engineering");
        request.setProfileSummary("Teacher summary");

        var result = profileService.updateProfile(teacherAccount.getAccountId(), request, null);

        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getData().getName()).isEqualTo("Updated Teacher");
    }

    @Test
    @DisplayName("更新不存在的账号应返回404")
    void shouldRejectUpdateForNonexistentAccount() {
        ProfileUpdateRequestDTO request = new ProfileUpdateRequestDTO();
        request.setName("Nobody");

        var result = profileService.updateProfile(99999L, request, null);

        assertThat(result.getCode()).isEqualTo(404);
        assertThat(result.getMessage()).isEqualTo("Account not found");
    }

    @Test
    @DisplayName("上传头像时无文件应返回400")
    void shouldRejectAvatarUploadWithoutFile() {
        var result = profileService.uploadAvatar(studentAccount.getAccountId(), null, null);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).isEqualTo("Please select a file");
    }

    @Test
    @DisplayName("上传不存在账号的头像应返回404")
    void shouldRejectAvatarUploadForNonexistentAccount() {
        org.springframework.mock.web.MockMultipartFile file =
            new org.springframework.mock.web.MockMultipartFile("file", "avatar.png", "image/png", "fake".getBytes());

        var result = profileService.uploadAvatar(99999L, file, null);

        assertThat(result.getCode()).isEqualTo(404);
        assertThat(result.getMessage()).isEqualTo("Account not found");
    }

    @Test
    @DisplayName("上传非图片格式的头像应返回400")
    void shouldRejectAvatarUploadWithWrongFormat() {
        org.springframework.mock.web.MockMultipartFile file =
            new org.springframework.mock.web.MockMultipartFile("file", "avatar.txt", "text/plain", "fake".getBytes());

        var result = profileService.uploadAvatar(studentAccount.getAccountId(), file, null);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).isEqualTo("Only PNG, JPG, and JPEG formats are allowed");
    }

    @Test
    @DisplayName("上传超大头像应返回400")
    void shouldRejectAvatarUploadWithExceedingSize() {
        byte[] largeData = new byte[6 * 1024 * 1024];
        org.springframework.mock.web.MockMultipartFile file =
            new org.springframework.mock.web.MockMultipartFile("file", "avatar.png", "image/png", largeData);

        var result = profileService.uploadAvatar(studentAccount.getAccountId(), file, null);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).isEqualTo("Image size exceeds 5MB limit");
    }

    @Test
    @DisplayName("非student/teacher账号上传头像应返回400")
    void shouldRejectAvatarUploadForAdminAccount() {
        Account adminAccount = accountRepository.save(Account.builder()
            .username("admin")
            .password(passwordEncoder.encode("Password123"))
            .email("admin@example.com")
            .identity(AccountIdentity.ADMIN)
            .isActive(true)
            .build());

        org.springframework.mock.web.MockMultipartFile file =
            new org.springframework.mock.web.MockMultipartFile("file", "avatar.png", "image/png", "fake".getBytes());

        var result = profileService.uploadAvatar(adminAccount.getAccountId(), file, null);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).isEqualTo("Only student and teacher accounts can upload avatars");
    }

    @Test
    @DisplayName("上传学生简历时无文件应返回400")
    void shouldRejectResumeUploadWithoutFile() {
        var result = profileService.uploadStudentResume(studentAccount.getAccountId(), null, null);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).isEqualTo("Please select a file");
    }

    @Test
    @DisplayName("上传非PDF简历应返回400")
    void shouldRejectResumeUploadWithWrongFormat() {
        org.springframework.mock.web.MockMultipartFile file =
            new org.springframework.mock.web.MockMultipartFile("file", "resume.txt", "text/plain", "fake".getBytes());

        var result = profileService.uploadStudentResume(studentAccount.getAccountId(), file, null);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).isEqualTo("Only PDF files are allowed");
    }

    @Test
    @DisplayName("上传简历超过5个应返回400")
    void shouldRejectResumeUploadWhenLimitExceeded() {
        java.util.List<java.util.Map<String, Object>> resumes = new java.util.ArrayList<>();
        for (int i = 0; i < 5; i++) {
            java.util.Map<String, Object> resume = new java.util.LinkedHashMap<>();
            resume.put("resumeId", java.util.UUID.randomUUID().toString());
            resume.put("name", "Resume " + i);
            resume.put("url", "/uploads/resumes/" + i + ".pdf");
            resume.put("isDefault", i == 0);
            resumes.add(resume);
        }
        studentAccount.getStudent().setResumeMetadata(resumes);
        studentRepository.save(studentAccount.getStudent());

        org.springframework.mock.web.MockMultipartFile file =
            new org.springframework.mock.web.MockMultipartFile("file", "resume.pdf", "application/pdf", "fake".getBytes());

        var result = profileService.uploadStudentResume(studentAccount.getAccountId(), file, null);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).isEqualTo("Maximum 5 resumes allowed");
    }

    @Test
    @DisplayName("非student账号上传简历应返回400")
    void shouldRejectResumeUploadForNonStudentAccount() {
        org.springframework.mock.web.MockMultipartFile file =
            new org.springframework.mock.web.MockMultipartFile("file", "resume.pdf", "application/pdf", "fake".getBytes());

        var result = profileService.uploadStudentResume(teacherAccount.getAccountId(), file, null);

        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).isEqualTo("Only student accounts can upload resumes");
    }

    @Test
    @DisplayName("删除不存在的简历应返回404")
    void shouldRejectDeleteResumeForNonexistentResume() {
        var result = profileService.deleteResume(studentAccount.getAccountId(), "fake-id", null);

        assertThat(result.getCode()).isEqualTo(404);
        assertThat(result.getMessage()).isEqualTo("Resume not found");
    }

    @Test
    @DisplayName("删除简历时学生不存在应返回404")
    void shouldRejectDeleteResumeForNonexistentStudent() {
        var result = profileService.deleteResume(99999L, "any-id", null);

        assertThat(result.getCode()).isEqualTo(404);
        assertThat(result.getMessage()).isEqualTo("Student not found");
    }

    @Test
    @DisplayName("设置默认简历时学生不存在应返回404")
    void shouldRejectSetDefaultResumeForNonexistentStudent() {
        var result = profileService.setDefaultResume(99999L, "any-id", null);

        assertThat(result.getCode()).isEqualTo(404);
        assertThat(result.getMessage()).isEqualTo("Student not found");
    }

    @Test
    @DisplayName("设置不存在的简历为默认应返回404")
    void shouldRejectSetDefaultResumeForNonexistentResume() {
        var result = profileService.setDefaultResume(studentAccount.getAccountId(), "fake-id", null);

        assertThat(result.getCode()).isEqualTo(404);
        assertThat(result.getMessage()).isEqualTo("Resume not found");
    }
}
