package com.cpt202.backend.modules.module1auth.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.dto.auth.RegisterRequestDTO;
import com.cpt202.backend.dto.auth.RegisterResponseDTO;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Student;
import com.cpt202.backend.entity.Teacher;
import com.cpt202.backend.enums.AccountIdentity;
import com.cpt202.backend.repository.AccountRepository;
import com.cpt202.backend.repository.StudentRepository;
import com.cpt202.backend.repository.TeacherRepository;
import com.cpt202.backend.service.OperationLogService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationService {

    private static final Logger log = LoggerFactory.getLogger(RegistrationService.class);

    private final AccountRepository accountRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final OperationLogService operationLogService;
    private final PasswordRecoveryService passwordRecoveryService;

    public RegistrationService(
        AccountRepository accountRepository,
        StudentRepository studentRepository,
        TeacherRepository teacherRepository,
        BCryptPasswordEncoder passwordEncoder,
        OperationLogService operationLogService,
        PasswordRecoveryService passwordRecoveryService
    ) {
        this.accountRepository = accountRepository;
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
        this.passwordEncoder = passwordEncoder;
        this.operationLogService = operationLogService;
        this.passwordRecoveryService = passwordRecoveryService;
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
                    .name(username)
                    .department("UNASSIGNED")
                    .build()
            );
        } else if (request.getIdentity() == AccountIdentity.TEACHER) {
            teacher = teacherRepository.save(
                Teacher.builder()
                    .name(username)
                    .department("UNASSIGNED")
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
            .securityQuestions(passwordRecoveryService.encodeRequiredSecurityQuestions(request.getSecurityQuestions()))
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
