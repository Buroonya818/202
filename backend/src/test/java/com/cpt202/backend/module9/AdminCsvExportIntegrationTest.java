package com.cpt202.backend.module9;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.enums.ApplicationRound;
import com.cpt202.backend.enums.ApplicationStatus;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ApplicationRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminCsvExportIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private AccountRepository accountRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private ApplicationRepository applicationRepository;
    @Autowired private EntityManager entityManager;

    @Test
    @DisplayName("CSV 导出应返回正确的 Content-Disposition 和标准表头行")
    void shouldReturnCsvWithHeaderRow() throws Exception {
        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");

        MvcResult result = mockMvc.perform(get("/api/admin/exports/full-projects.csv")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=accepted-students-full-projects.csv"))
            .andReturn();

        String csv = new String(result.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
        List<String> lines = Arrays.stream(csv.split("\n")).map(String::trim).filter(l -> !l.isBlank()).toList();
        assertThat(lines).isNotEmpty();
        assertThat(lines.getFirst())
            .isEqualTo("project_code,project_title,teacher_name,student_id,student_name,department,status");
    }

    @Test
    @DisplayName("满员项目的已接受学生应出现在 CSV 数据行中")
    void shouldIncludeFullProjectStudentInCsvExport() throws Exception {
        Account studentAccount = accountRepository.findByUsernameIgnoreCase("mia.wang24")
            .orElseThrow(() -> new IllegalStateException("Student account not found"));
        Project project = projectRepository.findByStatus(ProjectStatus.AVAILABLE).stream()
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("No available project found"));

        project.setCurrentMembers(project.getCapacity());
        projectRepository.saveAndFlush(project);

        applicationRepository.save(Application.builder()
            .student(studentAccount.getStudent())
            .teacher(project.getTeacher())
            .project(project)
            .status(ApplicationStatus.ACCEPTED)
            .applicationRound(ApplicationRound.NORMAL)
            .applyTime(LocalDateTime.now())
            .build());
        entityManager.flush();
        entityManager.clear();

        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");
        MvcResult result = mockMvc.perform(get("/api/admin/exports/full-projects.csv")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andReturn();

        String csv = new String(result.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
        assertThat(csv).contains(studentAccount.getStudent().getStudentId().toString());
    }

    @Test
    @DisplayName("未满员项目不应出现在 CSV 导出中")
    void shouldExcludeUnfilledProjectsFromExport() throws Exception {
        Project unfilledProject = projectRepository.findByStatus(ProjectStatus.AVAILABLE).stream()
            .filter(p -> p.getCapacity() != null && p.getCurrentMembers() != null
                && p.getCurrentMembers() < p.getCapacity())
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("No underfilled available project found"));

        String adminToken = loginAndGetToken("ADMIN", "Xjtu2026!");
        MvcResult result = mockMvc.perform(get("/api/admin/exports/full-projects.csv")
                .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
            .andExpect(status().isOk())
            .andReturn();

        String csv = new String(result.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
        List<String> dataLines = Arrays.stream(csv.split("\n"))
            .map(String::trim)
            .filter(l -> !l.isBlank())
            .skip(1)  // skip header
            .toList();

        boolean projectCodeAppears = dataLines.stream()
            .anyMatch(line -> line.contains(unfilledProject.getProjectCode()));
        assertThat(projectCodeAppears)
            .as("Underfilled project %s should not appear in CSV", unfilledProject.getProjectCode())
            .isFalse();
    }

    private String loginAndGetToken(String loginId, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"loginId":"%s","password":"%s"}
                    """.formatted(loginId, password)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        String token = root.path("data").path("token").asText();
        assertThat(token).isNotBlank();
        return token;
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
