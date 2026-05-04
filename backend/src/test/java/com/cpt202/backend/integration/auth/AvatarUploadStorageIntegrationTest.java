package com.cpt202.backend.integration.auth;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.repository.AccountRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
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
    @DisplayName("student resume delete persists metadata and link removal")
    void shouldPersistStudentResumeDelete() throws Exception {
        String token = loginAndGetToken("yuki.chen24", "Password123!");

        JsonNode uploadResponse = uploadResume(token, "student-resume.pdf");
        JsonNode resumeMetadata = uploadResponse.path("data").path("resumeMetadata");
        JsonNode uploadedResume = findResumeByName(resumeMetadata, "student-resume.pdf");
        String resumeId = uploadedResume.path("resumeId").asText();
        String resumeUrl = uploadedResume.path("url").asText();
        uploadedUrls.add(resumeUrl);

        MvcResult result = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/auth/profile/resumes/{resumeId}", resumeId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(response.path("code").asInt()).isEqualTo(200);

        entityManager.flush();
        entityManager.clear();

        Account account = accountRepository.findByUsernameIgnoreCase("yuki.chen24")
            .orElseThrow(() -> new IllegalStateException("Student account not found"));
        assertThat(account.getStudent().getResumeLinks()).doesNotContain(resumeUrl);
        assertThat(account.getStudent().getResumeMetadata())
            .extracting(item -> String.valueOf(item.get("resumeId")))
            .doesNotContain(resumeId);
    }

    @Test
    @DisplayName("legacy resume links get delete ids and can be removed from profile")
    void shouldDeleteLegacyResumeLinkFromProfile() throws Exception {
        String token = loginAndGetToken("yuki.chen24", "Password123!");
        String legacyUrl = "https://xjtlu.example.edu/resume/legacy-yuki.pdf";

        Account account = accountRepository.findByUsernameIgnoreCase("yuki.chen24")
            .orElseThrow(() -> new IllegalStateException("Student account not found"));
        account.getStudent().setResumeLinks(List.of(legacyUrl));
        account.getStudent().setResumeMetadata(null);
        accountRepository.save(account);
        entityManager.flush();
        entityManager.clear();

        MvcResult dashboardResult = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/flow/student/dashboard")
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode dashboardResponse = objectMapper.readTree(dashboardResult.getResponse().getContentAsString());
        JsonNode metadata = dashboardResponse.path("data").path("student").path("resumeMetadata");
        assertThat(metadata).hasSize(1);
        String legacyResumeId = metadata.get(0).path("resumeId").asText();
        assertThat(legacyResumeId).isNotBlank();

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/auth/profile/resumes/{resumeId}", legacyResumeId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk());
        entityManager.flush();
        entityManager.clear();

        Account reloaded = accountRepository.findByUsernameIgnoreCase("yuki.chen24")
            .orElseThrow(() -> new IllegalStateException("Student account not found"));
        assertThat(reloaded.getStudent().getResumeLinks()).doesNotContain(legacyUrl);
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
