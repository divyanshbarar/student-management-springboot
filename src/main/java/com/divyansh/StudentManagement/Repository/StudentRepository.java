package com.divyansh.StudentManagement.Repository;

import com.divyansh.StudentManagement.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {

    List<Student> findAllByDeletedFalse();

    List<Student> findAllByDeletedTrue();

    Optional<Student> findByIdAndDeletedFalse(Long id);

    Optional<Student> findByIdAndDeletedTrue(Long id);

    boolean existsByEmailAndDeletedFalse(String email);

    boolean existsByRollNoAndDeletedFalse(int rollNo);

    boolean existsByEmailAndDeletedFalseAndIdNot(String email, Long id);

    boolean existsByRollNoAndDeletedFalseAndIdNot(int rollNo, Long id);
}
