package com.cpt202.backend.repository;

import com.cpt202.backend.entity.Account;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByUsername(String username);

    Optional<Account> findByUsernameIgnoreCase(String username);

    Optional<Account> findByEmail(String email);

    Optional<Account> findByUsernameOrEmailOrPhone(String username, String email, String phone);

    Optional<Account> findByStudentStudentId(Long studentId);

    Optional<Account> findByTeacherTeacherId(Long teacherId);

    boolean existsByUsername(String username);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmail(String email);

    boolean existsByEmailAndAccountIdNot(String email, Long accountId);

    Optional<Account> findByPhone(String phone);

    boolean existsByPhoneAndAccountIdNot(String phone, Long accountId);
}
