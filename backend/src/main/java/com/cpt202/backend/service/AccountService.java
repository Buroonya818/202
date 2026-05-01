package com.cpt202.backend.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.auth.LoginRequestDTO;
import com.cpt202.backend.dto.auth.LoginResponseDTO;
import com.cpt202.backend.dto.auth.ProfileUpdateRequestDTO;
import com.cpt202.backend.dto.auth.RegisterRequestDTO;
import com.cpt202.backend.dto.auth.RegisterResponseDTO;
import com.cpt202.backend.dto.auth.UserInfoResponseDTO;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.repository.TeacherRepository;
import com.cpt202.backend.util.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AccountService {

    private static final Logger log = LoggerFactory.getLogger(AccountService.class);

    private final AccountRepository accountRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final OperationLogService operationLogService;

    public AccountService(
        AccountRepository accountRepository,
        StudentRepository studentRepository,
        TeacherRepository teacherRepository,
        BCryptPasswordEncoder passwordEncoder,
        JwtUtils jwtUtils,
        OperationLogService operationLogService
    ) {
        this.accountRepository = accountRepository;
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtils = jwtUtils;
        this.operationLogService = operationLogService;
    }

    @Transactional
    public Result<RegisterResponseDTO> register(RegisterRequestDTO request, HttpServletRequest servletRequest) {
        if (request.getIdentity() == AccountIdentity.ADMIN) {
            return Result.failure(400, "ADMIN registration is not allowed");
        }

        String username = normalizeRequired(request.getUsername());
        String password = request.getPassword();
        String confirmPassword = request.getConfirmPassword();
        String email = normalizeOptional(request.getEmail());
        String phone = normalizeOptional(request.getPhone());
        String passwordHintKeyword = normalizeRequired(request.getPasswordHintKeyword());

        if ("ADMIN".equalsIgnoreCase(username)) {
            return Result.failure(400, "This username is reserved for system administrators");
        }
        if (!password.equals(confirmPassword)) {
            return Result.failure(400, "Passwords do not match");
        }
        if (accountRepository.existsByUsernameIgnoreCase(username)) {
            return Result.failure(400, "Username already exists");
        }
        if (email != null && accountRepository.existsByEmail(email)) {
            return Result.failure(400, "Email already exists");
        }
        if (phone != null && accountRepository.findByUsernameOrEmailOrPhone(phone, phone, phone).isPresent()) {
            return Result.failure(400, "Phone already exists");
        }

        Student student = null;
        Teacher teacher = null;
        if (request.getIdentity() == AccountIdentity.STUDENT) {
            student = studentRepository.save(
                Student.builder()
                    .name(resolveDisplayName(request))
                    .department(resolveDepartment(request))
                    .major(request.getMajor())
                    .profileSummary(request.getProfileSummary())
                    .avatarUrl(request.getAvatarUrl())
                    .resumeLinks(request.getResumeLinks())
                    .build()
            );
        } else if (request.getIdentity() == AccountIdentity.TEACHER) {
            teacher = teacherRepository.save(
                Teacher.builder()
                    .name(resolveDisplayName(request))
                    .department(resolveDepartment(request))
                    .profileSummary(request.getProfileSummary())
                    .avatarUrl(request.getAvatarUrl())
                    .resumeUrl(request.getResumeUrl())
                    .email(email)
                    .phone(phone)
                    .build()
            );
        }

        Account account = Account.builder()
            .username(username)
            .password(passwordEncoder.encode(password))
            .email(email)
            .phone(phone)
            .passwordHintKeyword(passwordHintKeyword)
            .failedLoginAttempts(0)
            .identity(request.getIdentity())
            .student(student)
            .teacher(teacher)
            .isActive(true)
            .build();
        Account savedAccount = accountRepository.save(account);

        log.info("Mock captcha verification passed for username={}", username);
        if (email != null) {
            log.info("Mock email activation sent to {}, account activated immediately", email);
        }
        operationLogService.log(savedAccount.getAccountId(), "REGISTER", savedAccount.getUsername(), "Registered new account", true, servletRequest);

        return Result.success(
            "Register success",
            new RegisterResponseDTO(
                savedAccount.getAccountId(),
                savedAccount.getUsername(),
                savedAccount.getIdentity(),
                savedAccount.getIsActive()
            )
        );
    }

    @Transactional
    public Result<LoginResponseDTO> login(LoginRequestDTO request, HttpServletRequest servletRequest) {
        Optional<Account> accountOptional = resolveLoginAccount(request.getLoginId());

        if (accountOptional.isEmpty()) {
            return Result.failure(401, "Invalid credentials");
        }

        Account account = accountOptional.get();
        if (!Boolean.TRUE.equals(account.getIsActive())) {
            return Result.failure(403, "Account is inactive");
        }
        if (!passwordEncoder.matches(request.getPassword(), account.getPassword())) {
            int failedAttempts = (account.getFailedLoginAttempts() == null ? 0 : account.getFailedLoginAttempts()) + 1;
            account.setFailedLoginAttempts(failedAttempts);
            accountRepository.save(account);
            return new Result<>(
                401,
                "Invalid credentials",
                buildFailedLoginResponse(account, failedAttempts, failedAttempts >= 3)
            );
        }

        account.setFailedLoginAttempts(0);
        accountRepository.save(account);

        String token = jwtUtils.generateToken(account);
        String displayName = resolveLoginDisplayName(account);

        operationLogService.log(account.getAccountId(), "LOGIN", account.getUsername(), "User logged in", true, servletRequest);
        return Result.success(
            "Login success",
            new LoginResponseDTO(
                token,
                account.getAccountId(),
                account.getUsername(),
                account.getEmail(),
                account.getPhone(),
                account.getIdentity(),
                account.getIsActive(),
                displayName,
                account.getPreferredLanguage(),
                0,
                false,
                null
            )
        );
    }

    @Transactional
    public Result<UserInfoResponseDTO> getCurrentUserInfo(Long accountId) {
        Optional<Account> accountOptional = accountRepository.findById(accountId);
        if (accountOptional.isEmpty()) {
            return Result.failure(404, "Account not found");
        }

        Account account = accountOptional.get();
        UserInfoResponseDTO.UserInfoResponseDTOBuilder builder = UserInfoResponseDTO.builder()
            .accountId(account.getAccountId())
            .username(account.getUsername())
            .email(account.getEmail())
            .phone(account.getPhone())
            .identity(account.getIdentity())
            .isActive(account.getIsActive())
            .preferredLanguage(account.getPreferredLanguage());

        if (account.getIdentity() == AccountIdentity.STUDENT && account.getStudent() != null) {
            Student student = account.getStudent();
            builder
                .studentId(student.getStudentId())
                .name(student.getName())
                .department(student.getDepartment())
                .major(student.getMajor())
                .grade(student.getGrade())
                .studentNo(student.getStudentNo())
                .contactAddress(student.getContactAddress())
                .skills(student.getSkills())
                .avatarUrl(student.getAvatarUrl())
                .profileSummary(student.getProfileSummary())
                .resumeLinks(student.getResumeLinks())
                .resumeMetadata(student.getResumeMetadata());
        } else if (account.getIdentity() == AccountIdentity.TEACHER && account.getTeacher() != null) {
            Teacher teacher = account.getTeacher();
            builder
                .teacherId(teacher.getTeacherId())
                .name(teacher.getName())
                .department(teacher.getDepartment())
                .avatarUrl(teacher.getAvatarUrl())
                .profileSummary(teacher.getProfileSummary())
                .resumeUrl(teacher.getResumeUrl())
                .privacySettings(teacher.getPrivacySettings());
        } else {
            builder.name(account.getUsername());
        }

        return Result.success("Current user info fetched", builder.build());
    }

    @Transactional
    public Result<Void> setSecurityQuestions(Long accountId, Map<String, String> securityQuestions) {
        Optional<Account> accountOptional = accountRepository.findById(accountId);
        if (accountOptional.isEmpty()) {
            return Result.failure(404, "Account not found");
        }
        if (securityQuestions == null || securityQuestions.size() != 3) {
            return Result.failure(400, "Exactly 3 security questions are required");
        }

        Map<String, String> encodedQuestions = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : securityQuestions.entrySet()) {
            if (entry.getKey() == null || entry.getKey().isBlank() || entry.getValue() == null || entry.getValue().isBlank()) {
                return Result.failure(400, "Security question and answer cannot be blank");
            }
            encodedQuestions.put(entry.getKey(), passwordEncoder.encode(entry.getValue()));
        }

        Account account = accountOptional.get();
        account.setSecurityQuestions(encodedQuestions);
        accountRepository.save(account);
        return Result.success("Security questions updated", null);
    }

    public Result<List<String>> getResetSecurityQuestions(String loginId) {
        Optional<Account> accountOptional = accountRepository.findByUsernameOrEmailOrPhone(loginId, loginId, loginId);
        if (accountOptional.isEmpty()) {
            return Result.failure(404, "Account not found");
        }

        Map<String, String> storedQuestions = accountOptional.get().getSecurityQuestions();
        if (storedQuestions == null || storedQuestions.size() < 2) {
            return Result.failure(400, "Security questions have not been configured");
        }

        List<String> questions = new ArrayList<>(storedQuestions.keySet());
        Collections.shuffle(questions, ThreadLocalRandom.current());
        return Result.success("Security questions fetched", questions.subList(0, 2));
    }

    @Transactional
    public Result<Void> resetPassword(String loginId, Map<String, String> securityQuestions, String newPassword) {
        Optional<Account> accountOptional = accountRepository.findByUsernameOrEmailOrPhone(loginId, loginId, loginId);
        if (accountOptional.isEmpty()) {
            return Result.failure(404, "Account not found");
        }
        if (securityQuestions == null || securityQuestions.size() != 2) {
            return Result.failure(400, "Exactly 2 answers are required");
        }

        Account account = accountOptional.get();
        Map<String, String> storedQuestions = account.getSecurityQuestions();
        if (storedQuestions == null || storedQuestions.size() < 2) {
            return Result.failure(400, "Security questions have not been configured");
        }

        for (Map.Entry<String, String> entry : securityQuestions.entrySet()) {
            String storedHash = storedQuestions.get(entry.getKey());
            if (storedHash == null || entry.getValue() == null || !passwordEncoder.matches(entry.getValue(), storedHash)) {
                return Result.failure(400, "Security question verification failed");
            }
        }

        account.setPassword(passwordEncoder.encode(newPassword));
        account.setFailedLoginAttempts(0);
        accountRepository.save(account);
        return Result.success("Password reset success", null);
    }

    @Transactional
    public Result<UserInfoResponseDTO> uploadAvatar(Long accountId, MultipartFile file, HttpServletRequest servletRequest) {
        Optional<Account> accountOptional = accountRepository.findById(accountId);
        if (accountOptional.isEmpty()) {
            return Result.failure(404, "Account not found");
        }
        if (file == null || file.isEmpty()) {
            return Result.failure(400, "Please select a file");
        }
        String originalName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        if (!originalName.endsWith(".png") && !originalName.endsWith(".jpg") && !originalName.endsWith(".jpeg")) {
            return Result.failure(400, "Only PNG, JPG, and JPEG formats are allowed");
        }
        if (file.getSize() > 5L * 1024 * 1024) {
            return Result.failure(400, "Image size exceeds 5MB limit");
        }

        Account account = accountOptional.get();
        String avatarFolder;
        if (account.getIdentity() == AccountIdentity.STUDENT && account.getStudent() != null) {
            avatarFolder = "students";
        } else if (account.getIdentity() == AccountIdentity.TEACHER && account.getTeacher() != null) {
            avatarFolder = "teachers";
        } else {
            return Result.failure(400, "Only student and teacher accounts can upload avatars");
        }

        try {
            Path uploadDir = Paths.get("uploads", "avatars", avatarFolder);
            Files.createDirectories(uploadDir);
            String extension = originalName.substring(originalName.lastIndexOf("."));
            String safeName = accountId + "_" + UUID.randomUUID() + extension;
            Path targetPath = uploadDir.resolve(safeName);
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
            String publicUrl = "/uploads/avatars/" + avatarFolder + "/" + safeName;

            if (account.getIdentity() == AccountIdentity.STUDENT && account.getStudent() != null) {
                account.getStudent().setAvatarUrl(publicUrl);
                studentRepository.save(account.getStudent());
            } else if (account.getIdentity() == AccountIdentity.TEACHER && account.getTeacher() != null) {
                account.getTeacher().setAvatarUrl(publicUrl);
                teacherRepository.save(account.getTeacher());
            }

            operationLogService.log(accountId, "AVATAR_UPLOADED", account.getUsername(), "User avatar uploaded", true, servletRequest);
            return getCurrentUserInfo(accountId);
        } catch (IOException exception) {
            log.error("Failed to upload avatar for account {}", accountId, exception);
            return Result.failure(500, "Avatar upload failed");
        }
    }

    @Transactional
    public Result<UserInfoResponseDTO> uploadStudentResume(Long accountId, MultipartFile file, HttpServletRequest servletRequest) {
        Optional<Account> accountOptional = accountRepository.findById(accountId);
        if (accountOptional.isEmpty()) {
            return Result.failure(404, "Account not found");
        }
        if (file == null || file.isEmpty()) {
            return Result.failure(400, "Please select a file");
        }
        String originalName = file.getOriginalFilename() == null ? "resume.pdf" : file.getOriginalFilename();
        if (!originalName.toLowerCase().endsWith(".pdf")) {
            return Result.failure(400, "Only PDF files are allowed");
        }
        if (file.getSize() > 5L * 1024 * 1024) {
            return Result.failure(400, "File size exceeds 5MB limit");
        }

        Account account = accountOptional.get();
        if (account.getIdentity() != AccountIdentity.STUDENT || account.getStudent() == null) {
            return Result.failure(400, "Only student accounts can upload resumes");
        }

        Student student = account.getStudent();
        List<Map<String, Object>> resumeMetadata = student.getResumeMetadata() == null ? new ArrayList<>() : new ArrayList<>(student.getResumeMetadata());
        if (resumeMetadata.size() >= 5) {
            return Result.failure(400, "Maximum 5 resumes allowed");
        }

        try {
            Path uploadDir = Paths.get("uploads", "resumes");
            Files.createDirectories(uploadDir);
            String resumeId = UUID.randomUUID().toString();
            String safeName = resumeId + ".pdf";
            Path targetPath = uploadDir.resolve(safeName);
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
            String publicUrl = "/uploads/resumes/" + safeName;

            List<String> resumeLinks = student.getResumeLinks() == null ? new ArrayList<>() : new ArrayList<>(student.getResumeLinks());
            resumeLinks.add(publicUrl);

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("resumeId", resumeId);
            item.put("name", originalName);
            item.put("url", publicUrl);
            item.put("uploadedAt", LocalDateTime.now().toString());
            item.put("size", file.getSize());
            item.put("isDefault", resumeMetadata.isEmpty()); // First one is default
            resumeMetadata.add(item);

            student.setResumeLinks(resumeLinks);
            student.setResumeMetadata(resumeMetadata);
            studentRepository.save(student);
            operationLogService.log(accountId, "RESUME_UPLOADED", account.getUsername(), "Student resume uploaded", true, servletRequest);
            return getCurrentUserInfo(accountId);
        } catch (IOException exception) {
            log.error("Failed to upload resume for account {}", accountId, exception);
            return Result.failure(500, "Resume upload failed");
        }
    }

    @Transactional
    public Result<UserInfoResponseDTO> deleteResume(Long accountId, String resumeId, HttpServletRequest servletRequest) {
        Optional<Account> accountOptional = accountRepository.findById(accountId);
        if (accountOptional.isEmpty() || accountOptional.get().getStudent() == null) {
            return Result.failure(404, "Student not found");
        }

        Student student = accountOptional.get().getStudent();
        List<Map<String, Object>> metadata = student.getResumeMetadata();
        if (metadata == null) return Result.failure(404, "Resume not found");

        Map<String, Object> toDelete = null;
        for (Map<String, Object> item : metadata) {
            if (resumeId.equals(item.get("resumeId"))) {
                toDelete = item;
                break;
            }
        }

        if (toDelete == null) return Result.failure(404, "Resume not found");

        metadata.remove(toDelete);
        String url = (String) toDelete.get("url");
        if (student.getResumeLinks() != null) {
            student.getResumeLinks().remove(url);
        }

        // Delete physical file
        try {
            Path filePath = Paths.get(".").resolve(url.startsWith("/") ? url.substring(1) : url);
            Files.deleteIfExists(filePath);
        } catch (IOException e) {
            log.warn("Failed to delete physical file: {}", url);
        }

        // If deleted default, pick another one
        if (Boolean.TRUE.equals(toDelete.get("isDefault")) && !metadata.isEmpty()) {
            metadata.get(0).put("isDefault", true);
        }

        studentRepository.save(student);
        operationLogService.log(accountId, "RESUME_DELETED", accountOptional.get().getUsername(), "Student resume deleted", true, servletRequest);
        return getCurrentUserInfo(accountId);
    }

    @Transactional
    public Result<UserInfoResponseDTO> setDefaultResume(Long accountId, String resumeId, HttpServletRequest servletRequest) {
        Optional<Account> accountOptional = accountRepository.findById(accountId);
        if (accountOptional.isEmpty() || accountOptional.get().getStudent() == null) {
            return Result.failure(404, "Student not found");
        }

        Student student = accountOptional.get().getStudent();
        List<Map<String, Object>> metadata = student.getResumeMetadata();
        if (metadata == null) return Result.failure(404, "Resume not found");

        boolean found = false;
        for (Map<String, Object> item : metadata) {
            if (resumeId.equals(item.get("resumeId"))) {
                item.put("isDefault", true);
                found = true;
            } else {
                item.put("isDefault", false);
            }
        }

        if (!found) return Result.failure(404, "Resume not found");

        studentRepository.save(student);
        operationLogService.log(accountId, "RESUME_DEFAULT_SET", accountOptional.get().getUsername(), "Student default resume set", true, servletRequest);
        return getCurrentUserInfo(accountId);
    }

    @Transactional
    public Result<UserInfoResponseDTO> updateProfile(Long accountId, ProfileUpdateRequestDTO request, HttpServletRequest servletRequest) {
        Optional<Account> accountOptional = accountRepository.findById(accountId);
        if (accountOptional.isEmpty()) {
            return Result.failure(404, "Account not found");
        }

        Account account = accountOptional.get();

        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            if (accountRepository.existsByEmailAndAccountIdNot(request.getEmail().trim(), accountId)) {
                return Result.failure(400, "Email already exists");
            }
            account.setEmail(request.getEmail().trim());
        }
        if (request.getPhone() != null && !request.getPhone().isBlank()) {
            if (accountRepository.existsByPhoneAndAccountIdNot(request.getPhone().trim(), accountId)) {
                return Result.failure(400, "Phone already exists");
            }
            account.setPhone(request.getPhone().trim());
        }
        if (request.getPreferredLanguage() != null) {
            account.setPreferredLanguage(request.getPreferredLanguage());
        }

        if (account.getIdentity() == AccountIdentity.STUDENT && account.getStudent() != null) {
            Student student = account.getStudent();
            if (request.getName() != null) student.setName(request.getName());
            if (request.getDepartment() != null) student.setDepartment(request.getDepartment());
            if (request.getMajor() != null) student.setMajor(request.getMajor());
            if (request.getGrade() != null) student.setGrade(request.getGrade());
            if (request.getStudentNo() != null) student.setStudentNo(request.getStudentNo());
            if (request.getContactAddress() != null) student.setContactAddress(request.getContactAddress());
            if (request.getProfileSummary() != null) student.setProfileSummary(request.getProfileSummary());
            if (request.getSkills() != null) student.setSkills(request.getSkills());
            if (request.getResumeLinks() != null) student.setResumeLinks(request.getResumeLinks());
            if (request.getResumeMetadata() != null) student.setResumeMetadata(request.getResumeMetadata());
            if (Boolean.TRUE.equals(request.getRemoveAvatar())) {
                student.setAvatarUrl(null);
            } else if (request.getAvatarUrl() != null) {
                student.setAvatarUrl(request.getAvatarUrl());
            }
            studentRepository.save(student);
        } else if (account.getIdentity() == AccountIdentity.TEACHER && account.getTeacher() != null) {
            Teacher teacher = account.getTeacher();
            if (request.getName() != null) teacher.setName(request.getName());
            if (request.getDepartment() != null) teacher.setDepartment(request.getDepartment());
            if (request.getProfileSummary() != null) teacher.setProfileSummary(request.getProfileSummary());
            if (Boolean.TRUE.equals(request.getRemoveAvatar())) {
                teacher.setAvatarUrl(null);
            } else if (request.getAvatarUrl() != null) {
                teacher.setAvatarUrl(request.getAvatarUrl());
            }
            if (request.getEmail() != null) teacher.setEmail(request.getEmail());
            if (request.getPhone() != null) teacher.setPhone(request.getPhone());
            teacherRepository.save(teacher);
        }

        accountRepository.save(account);
        operationLogService.log(accountId, "PROFILE_UPDATED", account.getUsername(), "User profile updated", true, servletRequest);
        return getCurrentUserInfo(accountId);
    }

    private String resolveDisplayName(RegisterRequestDTO request) {
        if (request.getName() != null && !request.getName().isBlank()) {
            return request.getName();
        }
        return request.getUsername();
    }

    private String resolveDepartment(RegisterRequestDTO request) {
        if (request.getDepartment() != null && !request.getDepartment().isBlank()) {
            return request.getDepartment();
        }
        return "UNASSIGNED";
    }

    private Optional<Account> resolveLoginAccount(String loginId) {
        String normalizedLoginId = loginId == null ? "" : loginId.trim();
        Optional<Account> usernameMatch = accountRepository.findByUsernameIgnoreCase(normalizedLoginId);
        if (usernameMatch.isPresent()) {
            return usernameMatch;
        }
        return accountRepository.findByUsernameOrEmailOrPhone(normalizedLoginId, normalizedLoginId, normalizedLoginId);
    }

    private LoginResponseDTO buildFailedLoginResponse(Account account, int failedAttempts, boolean hintTriggered) {
        return new LoginResponseDTO(
            null,
            account.getAccountId(),
            account.getUsername(),
            account.getEmail(),
            account.getPhone(),
            account.getIdentity(),
            account.getIsActive(),
            resolveLoginDisplayName(account),
            account.getPreferredLanguage(),
            failedAttempts,
            hintTriggered,
            hintTriggered ? account.getPasswordHintKeyword() : null
        );
    }

    private String resolveLoginDisplayName(Account account) {
        String displayName = account.getUsername();
        if (account.getStudent() != null) {
            displayName = account.getStudent().getName();
        } else if (account.getTeacher() != null) {
            displayName = account.getTeacher().getName();
        }
        return displayName;
    }

    private String normalizeRequired(String value) {
        return value == null ? null : value.trim();
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
