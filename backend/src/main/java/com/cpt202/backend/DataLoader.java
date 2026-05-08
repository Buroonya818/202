package com.cpt202.backend;

import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.ProjectQuestion;
import com.cpt202.backend.entity.ProjectShowcaseProfile;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.SystemPolicySettings;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.enums.ProjectStatus;
import com.cpt202.backend.enums.RecommendationPolicy;
import com.cpt202.backend.enums.StudentGrade;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.ProjectQuestionRepository;
import com.cpt202.backend.repository.ProjectRepository;
import com.cpt202.backend.repository.ProjectShowcaseProfileRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.repository.SystemPolicySettingsRepository;
import com.cpt202.backend.repository.TeacherRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.sql.DataSource;
import lombok.Data;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataLoader.class);
    private static final List<String> RESET_TABLES = List.of(
        "ACTION_RATE_LIMIT_RECORD",
        "APPLICATION_QUESTION_ANSWER",
        "PROJECT_APPLICATION_QUESTION",
        "APPLICATION_OFFER",
        "APPLICATION_WITHDRAWAL",
        "APPLICATION_INTERVIEW",
        "APPLICATION_SUBMISSION",
        "APPLICATION",
        "EMERGENCY_NOTICE",
        "EVALUATION",
        "FAVORITE_PROJECT",
        "OPERATION_LOG",
        "PROJECT_LIKE",
        "PROJECT_MEMBER",
        "PROJECT_QUESTION",
        "PROJECT_CLOSURE",
        "PROJECT_SHOWCASE_PROFILE",
        "PROJECT",
        "SYSTEM_POLICY_SETTINGS",
        "ACCOUNT",
        "STUDENT",
        "TEACHER"
    );

    private final AccountRepository accountRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final ProjectRepository projectRepository;
    private final ProjectShowcaseProfileRepository projectShowcaseProfileRepository;
    private final SystemPolicySettingsRepository systemPolicySettingsRepository;
    private final ProjectQuestionRepository projectQuestionRepository;
    private final ObjectMapper objectMapper;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;
    private final boolean resetOnStartup;

    public DataLoader(
        AccountRepository accountRepository,
        StudentRepository studentRepository,
        TeacherRepository teacherRepository,
        ProjectRepository projectRepository,
        ProjectShowcaseProfileRepository projectShowcaseProfileRepository,
        SystemPolicySettingsRepository systemPolicySettingsRepository,
        ProjectQuestionRepository projectQuestionRepository,
        ObjectMapper objectMapper,
        BCryptPasswordEncoder passwordEncoder,
        DataSource dataSource,
        @Value("${app.seed.reset-on-startup:false}") boolean resetOnStartup
    ) {
        this.accountRepository = accountRepository;
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
        this.projectRepository = projectRepository;
        this.projectShowcaseProfileRepository = projectShowcaseProfileRepository;
        this.systemPolicySettingsRepository = systemPolicySettingsRepository;
        this.projectQuestionRepository = projectQuestionRepository;
        this.objectMapper = objectMapper;
        this.passwordEncoder = passwordEncoder;
        this.jdbcTemplate = new JdbcTemplate(dataSource);
        this.resetOnStartup = resetOnStartup;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (resetOnStartup) {
            resetDatabase();
        }
        if (accountRepository.count() > 0) {
            return;
        }

        try {
            ClassPathResource resource = new ClassPathResource("init-data.json");
            InitDataWrapper initData;
            try (InputStream inputStream = resource.getInputStream()) {
                initData = objectMapper.readValue(inputStream, InitDataWrapper.class);
            }

            List<Teacher> savedTeachers = new ArrayList<>();

            List<TeacherDTO> teacherDTOs = initData.getTeachers() == null ? List.of() : initData.getTeachers();
            for (TeacherDTO teacherDTO : teacherDTOs) {
                Teacher teacher = Teacher.builder()
                    .name(decodeUnicodeEscapes(teacherDTO.getName()))
                    .department(decodeUnicodeEscapes(teacherDTO.getDepartment()))
                    .avatarUrl(decodeUnicodeEscapes(teacherDTO.getAvatarUrl()))
                    .profileSummary(decodeUnicodeEscapes(teacherDTO.getProfileSummary()))
                    .resumeUrl(decodeUnicodeEscapes(teacherDTO.getResumeUrl()))
                    .privacySettings(teacherDTO.getPrivacySettings())
                    .build();

                Teacher savedTeacher = teacherRepository.save(teacher);
                savedTeachers.add(savedTeacher);

                Account teacherAccount = Account.builder()
                    .username(decodeUnicodeEscapes(teacherDTO.getUsername()))
                    .password(passwordEncoder.encode(teacherDTO.getPassword()))
                    .email(decodeUnicodeEscapes(teacherDTO.getEmail()))
                    .phone(decodeUnicodeEscapes(teacherDTO.getPhone()))
                    .identity(AccountIdentity.TEACHER)
                    .teacher(savedTeacher)
                    .isActive(true)
                    .build();
                accountRepository.save(teacherAccount);
            }

            List<StudentDTO> studentDTOs = initData.getStudents() == null ? List.of() : initData.getStudents();
            Account firstStudentAccount = null;
            String firstStudentName = null;
            for (StudentDTO studentDTO : studentDTOs) {
                Student student = Student.builder()
                    .name(decodeUnicodeEscapes(studentDTO.getName()))
                    .studentNo(decodeUnicodeEscapes(studentDTO.getStudentNo()))
                    .department(decodeUnicodeEscapes(studentDTO.getDepartment()))
                    .major(decodeUnicodeEscapes(studentDTO.getMajor()))
                    .grade(StudentGrade.valueOf(studentDTO.getGrade()))
                    .skills(decodeUnicodeList(studentDTO.getSkills()))
                    .avatarUrl(decodeUnicodeEscapes(studentDTO.getAvatarUrl()))
                    .profileSummary(decodeUnicodeEscapes(studentDTO.getProfileSummary()))
                    .resumeMetadata(decodeMetadataList(studentDTO.getResumeMetadata()))
                    .build();

                Student savedStudent = studentRepository.save(student);

                Account studentAccount = Account.builder()
                    .username(decodeUnicodeEscapes(studentDTO.getUsername()))
                    .password(passwordEncoder.encode(studentDTO.getPassword()))
                    .email(decodeUnicodeEscapes(studentDTO.getEmail()))
                    .phone(decodeUnicodeEscapes(studentDTO.getPhone()))
                    .identity(AccountIdentity.STUDENT)
                    .student(savedStudent)
                    .isActive(true)
                    .build();
                accountRepository.save(studentAccount);
                if (firstStudentAccount == null) {
                    firstStudentAccount = studentAccount;
                    firstStudentName = savedStudent.getName();
                }
            }

            log.info("Mock email activation: all imported accounts are activated by default");
            log.info("Mock captcha verification: import process bypassed external verification service");

            Account adminAccount = Account.builder()
                .username("ADMIN")
                .password(passwordEncoder.encode("Xjtu2026!"))
                .email("admin@xjtlu.edu.cn")
                .phone("+86 512 0000 0000")
                .identity(AccountIdentity.ADMIN)
                .isActive(true)
                .build();
            accountRepository.save(adminAccount);

            systemPolicySettingsRepository.save(
                SystemPolicySettings.builder()
                    .settingsId(1L)
                    .blindRecruiting(false)
                    .secondRoundEnabled(false)
                    .recommendationPolicy(RecommendationPolicy.DEFAULT)
                    .build()
            );

            List<ProjectDTO> projectDTOs = initData.getProjects() == null ? List.of() : initData.getProjects();
            Project firstSavedProject = null;
            for (ProjectDTO projectDTO : projectDTOs) {
                Integer teacherIndex = projectDTO.getTeacherIndex();
                if (teacherIndex == null || teacherIndex < 0 || teacherIndex >= savedTeachers.size()) {
                    throw new IllegalArgumentException(
                        "Invalid teacherIndex for project: " + projectDTO.getTitle() + ", teacherIndex=" + teacherIndex
                    );
                }

                Project project = Project.builder()
                    .title(decodeUnicodeEscapes(projectDTO.getTitle()))
                    .description(decodeUnicodeEscapes(projectDTO.getDescription()))
                    .keywords(resolveKeywords(projectDTO))
                    .topicArea(resolveTopicArea(projectDTO))
                    .cycleCode(resolveCycleCode())
                    .requiredSkills(decodeUnicodeList(projectDTO.getRequiredSkills()))
                    .capacity(projectDTO.getCapacity())
                    .currentMembers(projectDTO.getCurrentMembers() == null ? 0 : projectDTO.getCurrentMembers())
                    .raPositions(projectDTO.getRaPositions())
                    .tags(decodeUnicodeList(projectDTO.getTags()))
                    .status(resolveProjectStatus(projectDTO.getStatus()))
                    .teacher(savedTeachers.get(teacherIndex))
                    .build();

                Project savedProject = projectRepository.save(project);
                if (firstSavedProject == null) {
                    firstSavedProject = savedProject;
                }
                saveShowcaseProfileIfPresent(savedProject, projectDTO);
            }

            if (firstSavedProject != null && firstStudentAccount != null) {
                projectQuestionRepository.save(ProjectQuestion.builder()
                    .projectCode(firstSavedProject.getProjectCode())
                    .studentAccountId(firstStudentAccount.getAccountId())
                    .studentName(firstStudentName)
                    .question("Is this project open to students from other departments? I have relevant skills but come from a different school.")
                    .hidden(false)
                    .build());
                log.info("Seeded 1 demo Q&A question on project {}", firstSavedProject.getProjectCode());
            }

            log.info(
                "Init data loaded successfully: teachers={}, students={}, projects={}, admin=1",
                savedTeachers.size(),
                studentDTOs.size(),
                projectDTOs.size()
            );
        } catch (Exception exception) {
            log.error("Failed to load init-data.json into database", exception);
        }
    }

    private void resetDatabase() {
        log.warn("Reset-on-startup is enabled. Clearing database before seeding init-data.json");
        jdbcTemplate.execute("SET REFERENTIAL_INTEGRITY FALSE");
        try {
            for (String tableName : RESET_TABLES) {
                jdbcTemplate.execute("TRUNCATE TABLE " + tableName);
            }
        } finally {
            jdbcTemplate.execute("SET REFERENTIAL_INTEGRITY TRUE");
        }
    }

    private String resolveKeywords(ProjectDTO projectDTO) {
        return java.util.stream.Stream.concat(
                projectDTO.getRequiredSkills() == null ? java.util.stream.Stream.empty() : decodeUnicodeList(projectDTO.getRequiredSkills()).stream(),
                projectDTO.getTags() == null ? java.util.stream.Stream.empty() : decodeUnicodeList(projectDTO.getTags()).stream()
            )
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(value -> !value.isBlank())
            .collect(Collectors.collectingAndThen(
                Collectors.toCollection(LinkedHashSet::new),
                values -> String.join(", ", values)
            ));
    }

    private String resolveTopicArea(ProjectDTO projectDTO) {
        List<String> decodedTags = decodeUnicodeList(projectDTO.getTags());
        if (decodedTags != null) {
            for (String tag : decodedTags) {
                if (tag != null && !tag.isBlank()) {
                    return tag.trim();
                }
            }
        }
        List<String> decodedSkills = decodeUnicodeList(projectDTO.getRequiredSkills());
        if (decodedSkills != null) {
            for (String skill : decodedSkills) {
                if (skill != null && !skill.isBlank()) {
                    return skill.trim();
                }
            }
        }
        return "General";
    }

    private String decodeUnicodeEscapes(String value) {
        if (value == null || !value.contains("\\u")) {
            return value;
        }

        StringBuilder builder = new StringBuilder();
        for (int index = 0; index < value.length(); index++) {
            char current = value.charAt(index);
            if (current == '\\' && index + 5 < value.length() && value.charAt(index + 1) == 'u') {
                String hex = value.substring(index + 2, index + 6);
                try {
                    builder.append((char) Integer.parseInt(hex, 16));
                    index += 5;
                    continue;
                } catch (NumberFormatException ignored) {
                }
            }
            builder.append(current);
        }
        return builder.toString();
    }

    private List<String> decodeUnicodeList(List<String> values) {
        if (values == null) {
            return null;
        }
        return values.stream().map(this::decodeUnicodeEscapes).toList();
    }

    private List<Map<String, Object>> decodeMetadataList(List<Map<String, Object>> values) {
        if (values == null) {
            return null;
        }
        return values.stream()
            .map(item -> {
                Map<String, Object> copy = new LinkedHashMap<>();
                item.forEach((key, value) -> copy.put(key, value instanceof String text ? decodeUnicodeEscapes(text) : value));
                return copy;
            })
            .toList();
    }

    private String resolveCycleCode() {
        return "2026-Spring";
    }

    private ProjectStatus resolveProjectStatus(String rawStatus) {
        if (rawStatus == null || rawStatus.isBlank()) {
            return ProjectStatus.AVAILABLE;
        }
        try {
            return ProjectStatus.valueOf(rawStatus.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            log.warn("Unknown project status '{}' in init-data.json, falling back to AVAILABLE", rawStatus);
            return ProjectStatus.AVAILABLE;
        }
    }

    private void saveShowcaseProfileIfPresent(Project project, ProjectDTO projectDTO) {
        if (projectDTO.getPosterUrl() == null
            && projectDTO.getAcademicYear() == null
            && projectDTO.getLikesCount() == null
            && projectDTO.getIsExcellent() == null) {
            return;
        }
        projectShowcaseProfileRepository.save(ProjectShowcaseProfile.builder()
            .project(project)
            .posterUrl(decodeUnicodeEscapes(projectDTO.getPosterUrl()))
            .academicYear(projectDTO.getAcademicYear())
            .likesCount(projectDTO.getLikesCount() == null ? 0 : projectDTO.getLikesCount())
            .isExcellent(projectDTO.getIsExcellent() != null && projectDTO.getIsExcellent())
            .build());
    }

    @Data
    private static class InitDataWrapper {
        private List<StudentDTO> students;
        private List<TeacherDTO> teachers;
        private List<ProjectDTO> projects;
    }

    @Data
    private static class StudentDTO {
        private String username;
        private String password;
        private String name;
        private String studentNo;
        private String email;
        private String phone;
        private String department;
        private String major;
        private String grade;
        private List<String> skills;
        private String profileSummary;
        private String avatarUrl;
        private List<Map<String, Object>> resumeMetadata;
    }

    @Data
    private static class TeacherDTO {
        private String username;
        private String password;
        private String name;
        private String email;
        private String phone;
        private String department;
        private String profileSummary;
        private Map<String, Object> privacySettings;
        private String avatarUrl;
        private String resumeUrl;
    }

    @Data
    private static class ProjectDTO {
        private Integer teacherIndex;
        private String title;
        private String description;
        private List<String> requiredSkills;
        private Integer capacity;
        private Integer currentMembers;
        private Integer raPositions;
        private List<String> tags;
        private String posterUrl;
        private String status;
        private Integer academicYear;
        private Integer likesCount;
        private Boolean isExcellent;
    }
}
