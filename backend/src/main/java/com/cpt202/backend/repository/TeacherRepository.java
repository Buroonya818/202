package com.cpt202.backend.repository;

import com.cpt202.backend.entity.Teacher;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TeacherRepository extends JpaRepository<Teacher, Long> {

    List<Teacher> findByDepartment(String department);
}
