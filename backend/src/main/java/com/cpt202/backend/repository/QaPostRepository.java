package com.cpt202.backend.repository;

import com.cpt202.backend.entity.QaPost;
import com.cpt202.backend.enums.QaPostStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QaPostRepository extends JpaRepository<QaPost, Long> {
    List<QaPost> findByStatusOrderByUpdatedAtDesc(QaPostStatus status);
    List<QaPost> findByStatusNotOrderByUpdatedAtDesc(QaPostStatus status);
}
