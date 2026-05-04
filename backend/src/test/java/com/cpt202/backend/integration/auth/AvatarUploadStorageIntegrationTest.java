package com.cpt202.backend.integration.auth;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.StudentGrade;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:avatar-upload-storage;MODE=MYSQL;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.sql.init.mode=never",
    "app.seed.reset-on-startup=false"
})
@AutoConfigureMockMvc
@Transactional
class AvatarUploadStorageIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Autowired
    private EntityManager entityManager;

    private final List<String> uploadedUrls = new ArrayList<>();

    @AfterEach
    void deleteUploadedFiles() {
        for (String url : uploadedUrls) {
            try {
                Path path = Path.of(".").resolve(url.startsWith("/") ? url.substring(1) : url);
                Files.deleteIfExists(path);
            } catch (IOException ignored) {
                // Best-effort cleanup for files created by this test.
            }
        }
    }

    @Test
    @DisplayName("student avatar upload stores the file under the student avatar directory")
    void shouldStoreStudentAvatarUnderStudentAvatarDirectory() throws Exception {
        String token = loginAndGetToken("yuki.chen24", "Password123!");

        JsonNode response = uploadAvatar(token, "student-avatar.png");

        String avatarUrl = response.path("data").path("avatarUrl").asText();
        uploadedUrls.add(avatarUrl);
        assertThat(avatarUrl).startsWith("/uploads/avatars/students/");
        assertThat(Files.exists(Path.of(".").resolve(avatarUrl.substring(1)))).isTrue();

        Account account = accountRepository.findByUsernameIgnoreCase("yuki.chen24")
            .orElseThrow(() -> new IllegalStateException("Student account not found"));
        assertThat(account.getStudent().getAvatarUrl()).isEqualTo(avatarUrl);
    }

    @Test
    @DisplayName("teacher avatar upload stores the file under the teacher avatar directory")
    void shouldStoreTeacherAvatarUnderTeacherAvatarDirectory() throws Exception {
        String token = loginAndGetToken("prof.sun", "Password123!");

        JsonNode response = uploadAvatar(token, "teacher-avatar.jpg");

        String avatarUrl = response.path("data").path("avatarUrl").asText();
        uploadedUrls.add(avatarUrl);
        assertThat(avatarUrl).startsWith("/uploads/avatars/teachers/");
        assertThat(Files.exists(Path.of(".").resolve(avatarUrl.substring(1)))).isTrue();

        Account account = accountRepository.findByUsernameIgnoreCase("prof.sun")
            .orElseThrow(() -> new IllegalStateException("Teacher account not found"));
        assertThat(account.getTeacher().getAvatarUrl()).isEqualTo(avatarUrl);
    }

    @Test
    @DisplayName("teacher profile contact updates use account email and phone only")
    void shouldUseAccountAsOnlyTeacherContactSource() throws Exception {
        String token = loginAndGetToken("prof.sun", "Password123!");
        String updatedEmail = "haoran.sun.account-only@example.test";
        String updatedPhone = "+86 13910008888";

        JsonNode profileResponse = postProfile(token, """
            {
              "email": "%s",
              "phone": "%s",
              "name": "Dr. Haoran Sun"
            }
            """.formatted(updatedEmail, updatedPhone));
        assertThat(profileResponse.path("data").path("email").asText()).isEqualTo(updatedEmail);
        assertThat(profileResponse.path("data").path("phone").asText()).isEqualTo(updatedPhone);

        JsonNode dashboardResponse = getJson("/api/flow/teacher/dashboard", token);
        assertThat(dashboardResponse.path("data").path("teacher").path("email").asText()).isEqualTo(updatedEmail);
        assertThat(dashboardResponse.path("data").path("teacher").path("phone").asText()).isEqualTo(updatedPhone);

        entityManager.flush();
        entityManager.clear();

        Account account = accountRepository.findByUsernameIgnoreCase("prof.sun")
            .orElseThrow(() -> new IllegalStateException("Teacher account not found"));
        assertThat(account.getEmail()).isEqualTo(updatedEmail);
        assertThat(account.getPhone()).isEqualTo(updatedPhone);
        assertThat(account.getTeacher()).isNotNull();
        assertThatNoException().isThrownBy(() -> Teacher.class.getDeclaredField("name"));
        assertThatNoException().isThrownBy(() -> Teacher.class.getDeclaredField("department"));
        assertThatThrownBy(() -> Teacher.class.getDeclaredField("email")).isInstanceOf(NoSuchFieldException.class);
        assertThatThrownBy(() -> Teacher.class.getDeclaredField("phone")).isInstanceOf(NoSuchFieldException.class);
    }

    @Test
    @DisplayName("student resume upload stores a single metadata item without resume links")
    void shouldPersistStudentResumeUploadAsMetadataOnly() throws Exception {
        String username = createStudentAccount("resume.upload");
        String token = loginAndGetToken(username, "Password123!");

        JsonNode uploadResponse = uploadResume(token, "student-resume.pdf");
        assertThat(uploadResponse.path("data").has("resumeLinks")).isFalse();

        JsonNode resumeMetadata = uploadResponse.path("data").path("resumeMetadata");
        assertThat(resumeMetadata).hasSize(1);
        JsonNode uploadedResume = findResumeByName(resumeMetadata, "student-resume.pdf");
        String resumeUrl = uploadedResume.path("url").asText();
        uploadedUrls.add(resumeUrl);
        assertThat(uploadedResume.path("resumeId").asText()).isNotBlank();
        assertThat(resumeUrl).startsWith("/uploads/resumes/");
        assertThat(uploadedResume.path("uploadedAt").asText()).isNotBlank();
        assertThat(uploadedResume.path("size").asLong()).isEqualTo(4L);
        assertThat(uploadedResume.path("isDefault").asBoolean()).isTrue();

        entityManager.flush();
        entityManager.clear();

        Account account = accountRepository.findByUsernameIgnoreCase(username)
            .orElseThrow(() -> new IllegalStateException("Student account not found"));
        assertThat(account.getStudent().getResumeMetadata()).hasSize(1);
        assertThatThrownBy(() -> Student.class.getDeclaredField("resumeLinks")).isInstanceOf(NoSuchFieldException.class);
    }

    @Test
    @DisplayName("student resume delete removes metadata and reassigns the default")
    void shouldPersistStudentResumeDeleteAsMetadataOnly() throws Exception {
        String username = createStudentAccount("resume.delete");
        String token = loginAndGetToken(username, "Password123!");

        JsonNode firstUpload = uploadResume(token, "first-resume.pdf");
        JsonNode firstResume = findResumeByName(firstUpload.path("data").path("resumeMetadata"), "first-resume.pdf");
        String firstResumeId = firstResume.path("resumeId").asText();
        uploadedUrls.add(firstResume.path("url").asText());

        JsonNode secondUpload = uploadResume(token, "second-resume.pdf");
        JsonNode secondResume = findResumeByName(secondUpload.path("data").path("resumeMetadata"), "second-resume.pdf");
        String secondResumeId = secondResume.path("resumeId").asText();
        uploadedUrls.add(secondResume.path("url").asText());

        MvcResult result = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/auth/profile/resumes/{resumeId}", firstResumeId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(response.path("code").asInt()).isEqualTo(200);
        assertThat(response.path("data").has("resumeLinks")).isFalse();
        JsonNode metadataAfterDelete = response.path("data").path("resumeMetadata");
        assertThat(metadataAfterDelete).hasSize(1);
        assertThat(metadataAfterDelete.get(0).path("resumeId").asText()).isEqualTo(secondResumeId);
        assertThat(metadataAfterDelete.get(0).path("isDefault").asBoolean()).isTrue();

        entityManager.flush();
        entityManager.clear();

        Account account = accountRepository.findByUsernameIgnoreCase(username)
            .orElseThrow(() -> new IllegalStateException("Student account not found"));
        assertThat(account.getStudent().getResumeMetadata())
            .extracting(item -> String.valueOf(item.get("resumeId")))
            .containsExactly(secondResumeId);
    }

    private JsonNode uploadAvatar(String token, String filename) throws Exception {
        MockMultipartFile file = new MockMultipartFile(
            "file",
            filename,
            MediaType.IMAGE_PNG_VALUE,
            new byte[] {1, 2, 3, 4}
        );

        MvcResult result = mockMvc.perform(multipart("/api/auth/profile/avatar")
                .file(file)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(response.path("code").asInt()).isEqualTo(200);
        return response;
    }

    private JsonNode uploadResume(String token, String filename) throws Exception {
        MockMultipartFile file = new MockMultipartFile(
            "file",
            filename,
            MediaType.APPLICATION_PDF_VALUE,
            new byte[] {1, 2, 3, 4}
        );

        MvcResult result = mockMvc.perform(multipart("/api/auth/profile/resume")
                .file(file)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(response.path("code").asInt()).isEqualTo(200);
        return response;
    }

    private JsonNode postProfile(String token, String body) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/profile")
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .content(body))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(response.path("code").asInt()).isEqualTo(200);
        return response;
    }

    private JsonNode getJson(String url, String token) throws Exception {
        MvcResult result = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(url)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(response.path("code").asInt()).isEqualTo(200);
        return response;
    }

    private JsonNode findResumeByName(JsonNode metadata, String filename) {
        assertThat(metadata.isArray()).isTrue();
        for (JsonNode item : metadata) {
            if (filename.equals(item.path("name").asText())) {
                return item;
            }
        }
        throw new AssertionError("Resume metadata not found for " + filename);
    }

    private String createStudentAccount(String prefix) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toLowerCase();
        String username = prefix + "." + suffix;
        Student student = studentRepository.saveAndFlush(Student.builder()
            .name("Resume Metadata Student")
            .department("Computer Science")
            .major("Software Engineering")
            .grade(StudentGrade.JUNIOR)
            .studentNo("RM-" + suffix)
            .skills(List.of("Java"))
            .profileSummary("Student account for resume metadata coverage")
            .build());
        accountRepository.saveAndFlush(Account.builder()
            .username(username)
            .password(passwordEncoder.encode("Password123!"))
            .email(username + "@example.test")
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .isActive(true)
            .build());
        return username;
    }

    private String loginAndGetToken(String loginId, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"loginId":"%s","password":"%s"}
                    """.formatted(loginId, password)))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(response.path("code").asInt()).isEqualTo(200);
        String token = response.path("data").path("token").asText();
        assertThat(token).isNotBlank();
        return token;
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
