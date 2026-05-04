package com.cpt202.backend.integration.flow;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectShowcaseProfile;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.enums.StudentGrade;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.ProjectShowcaseProfileRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.repository.TeacherRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:project-showcase-profile-boundary;MODE=MYSQL;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.sql.init.mode=never",
    "app.seed.reset-on-startup=false"
})
@AutoConfigureMockMvc
@Transactional
class ProjectShowcaseProfileBoundaryIntegrationTest {

    private static final String PASSWORD = "Password123!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ProjectShowcaseProfileRepository projectShowcaseProfileRepository;

    private String studentUsername;
    private String teacherUsername;
    private String projectCode;
    private String profilePosterUrl;

    @BeforeEach
    void setUpShowcaseProfileData() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toLowerCase();
        String uniqueKeyword = "ShowcaseProfile" + suffix;
        profilePosterUrl = "/posters/" + uniqueKeyword + ".pdf";

        Teacher teacher = teacherRepository.saveAndFlush(Teacher.builder()
            .name("Showcase Profile Teacher")
            .department("Computer Science")
            .profileSummary("Teacher account for showcase profile boundary testing")
            .build());
        teacherUsername = "showcase.teacher." + suffix;
        accountRepository.saveAndFlush(Account.builder()
            .username(teacherUsername)
            .password(passwordEncoder.encode(PASSWORD))
            .email(teacherUsername + "@example.test")
            .identity(AccountIdentity.TEACHER)
            .teacher(teacher)
            .isActive(true)
            .build());

        Student student = studentRepository.saveAndFlush(Student.builder()
            .name("Showcase Profile Student")
            .department("Computer Science")
            .major("Software Engineering")
            .grade(StudentGrade.JUNIOR)
            .studentNo("SP-" + suffix)
            .skills(List.of("Vue", "Spring Boot"))
            .resumeMetadata(List.of(resumeMetadataItem(uniqueKeyword + ".pdf", "/uploads/resumes/" + uniqueKeyword + ".pdf", true)))
            .profileSummary("Student account for showcase profile boundary testing")
            .build());
        studentUsername = "showcase.student." + suffix;
        accountRepository.saveAndFlush(Account.builder()
            .username(studentUsername)
            .password(passwordEncoder.encode(PASSWORD))
            .email(studentUsername + "@example.test")
            .identity(AccountIdentity.STUDENT)
            .student(student)
            .isActive(true)
            .build());

        Project project = projectRepository.saveAndFlush(Project.builder()
            .title(uniqueKeyword + " Completed Project")
            .description("Completed project whose public display belongs to the showcase profile table.")
            .keywords(uniqueKeyword)
            .topicArea("Showcase")
            .cycleCode("2026-Spring")
            .requiredSkills(List.of("Spring Boot", "Vue"))
            .capacity(2)
            .currentMembers(2)
            .raPositions(0)
            .tags(List.of("Showcase", uniqueKeyword))
            .status(ProjectStatus.COMPLETED)
            .teacher(teacher)
            .build());
        projectCode = project.getProjectCode();

        projectShowcaseProfileRepository.saveAndFlush(ProjectShowcaseProfile.builder()
            .project(project)
            .posterUrl(profilePosterUrl)
            .academicYear(2022)
            .likesCount(77)
            .isExcellent(true)
            .build());
    }

    @Test
    @DisplayName("Showcase and project detail read public display data from the Module 8 showcase profile")
    void shouldReadShowcaseDisplayDataFromProjectShowcaseProfile() throws Exception {
        String studentToken = loginAndGetToken(studentUsername);
        String teacherToken = loginAndGetToken(teacherUsername);

        JsonNode showcase = getJson("/api/flow/showcase", studentToken);
        JsonNode showcaseProject = findShowcaseProject(showcase.path("data").path("projects"), projectCode);
        assertThat(showcase.path("data").path("availableYears").toString()).contains("2022");
        assertThat(showcaseProject.path("cover").asText()).isEqualTo(profilePosterUrl);
        assertThat(showcaseProject.path("year").asInt()).isEqualTo(2022);
        assertThat(showcaseProject.path("likes").asInt()).isEqualTo(77);
        assertThat(showcaseProject.path("liked").asBoolean()).isFalse();
        assertThat(showcaseProject.path("isExcellent").asBoolean()).isTrue();

        JsonNode detail = getJson("/api/flow/student/projects/" + projectCode, studentToken).path("data");
        assertThat(detail.path("posterUrl").asText()).isEqualTo(profilePosterUrl);
        assertThat(detail.path("outcomePosterUrl").asText()).isEqualTo(profilePosterUrl);
        assertThat(detail.path("outcomePublished").asBoolean()).isTrue();

        assertBusinessSuccess(postJson("/api/flow/showcase/" + projectCode + "/like", teacherToken, Map.of()));
        assertShowcaseLikesState(teacherToken, 78, true);

        assertBusinessSuccess(postJson("/api/flow/showcase/" + projectCode + "/like", teacherToken, Map.of()));
        assertShowcaseLikesState(teacherToken, 78, true);

        assertBusinessSuccess(deleteJson("/api/flow/showcase/" + projectCode + "/like", teacherToken));
        assertShowcaseLikesState(teacherToken, 77, false);

        assertBusinessSuccess(deleteJson("/api/flow/showcase/" + projectCode + "/like", teacherToken));
        assertShowcaseLikesState(teacherToken, 77, false);
    }

    private JsonNode getJson(String url, String token) throws Exception {
        MvcResult result = mockMvc.perform(get(url)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode postJson(String url, String token, Object body) throws Exception {
        MvcResult result = mockMvc.perform(post(url)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)))
            .andExpect(status().isOk())
            .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode deleteJson(String url, String token) throws Exception {
        MvcResult result = mockMvc.perform(delete(url)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
            .andExpect(status().isOk())
            .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private void assertShowcaseLikesState(String token, int expectedLikes, boolean expectedLiked) throws Exception {
        JsonNode showcase = getJson("/api/flow/showcase", token);
        JsonNode showcaseProject = findShowcaseProject(showcase.path("data").path("projects"), projectCode);
        assertThat(showcaseProject.path("likes").asInt()).isEqualTo(expectedLikes);
        assertThat(showcaseProject.path("liked").asBoolean()).isEqualTo(expectedLiked);
    }

    private void assertBusinessSuccess(JsonNode response) {
        assertThat(response.path("code").asInt()).isEqualTo(200);
    }

    private JsonNode findShowcaseProject(JsonNode projects, String expectedProjectCode) {
        for (JsonNode project : projects) {
            if (expectedProjectCode.equals(project.path("projectCode").asText())) {
                return project;
            }
        }
        throw new IllegalStateException("Showcase project not found: " + expectedProjectCode);
    }

    private String loginAndGetToken(String loginId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"loginId":"%s","password":"%s"}
                    """.formatted(loginId, PASSWORD)))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertBusinessSuccess(response);
        String token = response.path("data").path("token").asText();
        assertThat(token).isNotBlank();
        return token;
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private Map<String, Object> resumeMetadataItem(String name, String url, boolean isDefault) {
        return Map.of(
            "resumeId", UUID.randomUUID().toString(),
            "name", name,
            "url", url,
            "uploadedAt", "2026-05-04T00:00:00",
            "size", 1024L,
            "isDefault", isDefault
        );
    }
}
