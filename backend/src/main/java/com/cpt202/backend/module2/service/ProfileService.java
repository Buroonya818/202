package com.cpt202.backend.module2.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.auth.ProfileUpdateRequestDTO;
import com.cpt202.backend.dto.auth.UserInfoResponseDTO;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.repository.TeacherRepository;
import com.cpt202.backend.shared.service.OperationLogService;
import com.cpt202.backend.util.ResumeMetadataUtils;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ProfileService {

    private static final Logger log = LoggerFactory.getLogger(ProfileService.class);

    private final AccountRepository accountRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final OperationLogService operationLogService;

    public ProfileService(
        AccountRepository accountRepository,
        StudentRepository studentRepository,
        TeacherRepository teacherRepository,
        OperationLogService operationLogService
    ) {
        this.accountRepository = accountRepository;
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
        this.operationLogService = operationLogService;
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
                .resumeMetadata(ResumeMetadataUtils.normalize(student.getResumeMetadata(), student.getResumeLinks()));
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
        List<Map<String, Object>> resumeMetadata = ResumeMetadataUtils.normalize(student.getResumeMetadata(), student.getResumeLinks());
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
            item.put("isDefault", resumeMetadata.isEmpty());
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
        List<Map<String, Object>> metadata = ResumeMetadataUtils.normalize(student.getResumeMetadata(), student.getResumeLinks());
        if (metadata.isEmpty()) {
            return Result.failure(404, "Resume not found");
        }

        Map<String, Object> toDelete = null;
        for (Map<String, Object> item : metadata) {
            if (ResumeMetadataUtils.matchesResumeId(item, resumeId)) {
                toDelete = item;
                break;
            }
        }

        if (toDelete == null) {
            return Result.failure(404, "Resume not found");
        }

        metadata.remove(toDelete);
        String url = (String) toDelete.get("url");
        List<String> resumeLinks = student.getResumeLinks() == null ? new ArrayList<>() : new ArrayList<>(student.getResumeLinks());
        resumeLinks.remove(url);

        if (url != null && url.startsWith("/uploads/")) {
            try {
                Path filePath = Paths.get(".").resolve(url.substring(1));
                Files.deleteIfExists(filePath);
            } catch (IOException exception) {
                log.warn("Failed to delete physical file: {}", url);
            }
        }

        if (Boolean.TRUE.equals(toDelete.get("isDefault")) && !metadata.isEmpty()) {
            metadata.get(0).put("isDefault", true);
        }

        student.setResumeLinks(resumeLinks);
        student.setResumeMetadata(metadata);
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
        List<Map<String, Object>> metadata = ResumeMetadataUtils.normalize(student.getResumeMetadata(), student.getResumeLinks());
        if (metadata.isEmpty()) {
            return Result.failure(404, "Resume not found");
        }

        boolean found = false;
        for (Map<String, Object> item : metadata) {
            if (ResumeMetadataUtils.matchesResumeId(item, resumeId)) {
                item.put("isDefault", true);
                found = true;
            } else {
                item.put("isDefault", false);
            }
        }

        if (!found) {
            return Result.failure(404, "Resume not found");
        }

        student.setResumeMetadata(metadata);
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
}
