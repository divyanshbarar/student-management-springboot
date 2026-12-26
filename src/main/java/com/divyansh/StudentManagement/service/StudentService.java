package com.divyansh.StudentManagement.service;

import com.divyansh.StudentManagement.Repository.StudentRepository;
import com.divyansh.StudentManagement.dto.StudentRequest;
import com.divyansh.StudentManagement.dto.StudentResponse;
import com.divyansh.StudentManagement.entity.Student;
import com.divyansh.StudentManagement.exception.BadRequestException;
import com.divyansh.StudentManagement.exception.DuplicateResourceException;
import com.divyansh.StudentManagement.exception.ResourceNotFoundException;
import com.divyansh.StudentManagement.mapper.StudentMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class StudentService {

    private final StudentRepository studentRepository;

    public StudentService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    @Transactional
    public StudentResponse createStudent(StudentRequest request) {
        validateRequest(request);
        String normalizedEmail = request.email().trim().toLowerCase();

        if (studentRepository.existsByEmailAndDeletedFalse(normalizedEmail)) {
            throw new DuplicateResourceException("Student already exists with email: " + normalizedEmail);
        }
        if (studentRepository.existsByRollNoAndDeletedFalse(request.rollNo())) {
            throw new DuplicateResourceException("Student already exists with roll number: " + request.rollNo());
        }

        Student student = StudentMapper.toEntity(request);
        Student saved = studentRepository.save(student);
        return StudentMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> getAllStudents() {
        return studentRepository.findAllByDeletedFalse()
                .stream()
                .map(StudentMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> getDeletedStudents() {
        return studentRepository.findAllByDeletedTrue()
                .stream()
                .map(StudentMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public StudentResponse getStudentById(Long id) {
        Student student = studentRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + id));
        return StudentMapper.toResponse(student);
    }

    @Transactional
    public StudentResponse updateStudent(Long id, StudentRequest request) {
        validateRequest(request);
        String normalizedEmail = request.email().trim().toLowerCase();

        Student existing = studentRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + id));

        if (studentRepository.existsByEmailAndDeletedFalseAndIdNot(normalizedEmail, id)) {
            throw new DuplicateResourceException("Another student already exists with email: " + normalizedEmail);
        }
        if (studentRepository.existsByRollNoAndDeletedFalseAndIdNot(request.rollNo(), id)) {
            throw new DuplicateResourceException("Another student already exists with roll number: " + request.rollNo());
        }

        StudentMapper.updateEntity(existing, request);
        Student updated = studentRepository.save(existing);
        return StudentMapper.toResponse(updated);
    }

    @Transactional
    public void softDeleteStudent(Long id) {
        Student existing = studentRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + id));

        existing.setDeleted(true);
        existing.setDeletedAt(LocalDateTime.now());
        studentRepository.save(existing);
    }

    @Transactional
    public StudentResponse restoreStudent(Long id) {
        Student existing = studentRepository.findByIdAndDeletedTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Soft-deleted student not found with id: " + id));

        if (studentRepository.existsByEmailAndDeletedFalseAndIdNot(existing.getEmail(), id)) {
            throw new DuplicateResourceException(
                    "Cannot restore: another active student already uses email: " + existing.getEmail());
        }
        if (studentRepository.existsByRollNoAndDeletedFalseAndIdNot(existing.getRollNo(), id)) {
            throw new DuplicateResourceException(
                    "Cannot restore: another active student already uses roll number: " + existing.getRollNo());
        }

        existing.setDeleted(false);
        existing.setDeletedAt(null);
        Student restored = studentRepository.save(existing);
        return StudentMapper.toResponse(restored);
    }

    @Transactional
    public void deleteStudent(Long id) {
        Student existing = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + id));

        studentRepository.delete(existing);
    }

    private void validateRequest(StudentRequest request) {
        if (request == null) {
            throw new BadRequestException("Student request body is required");
        }
        if (request.name() == null || request.name().isBlank()) {
            throw new BadRequestException("Student name is required");
        }
        if (request.age() == null || request.age() <= 0) {
            throw new BadRequestException("Student age must be greater than 0");
        }
        if (request.email() == null || request.email().isBlank() || !request.email().contains("@")) {
            throw new BadRequestException("A valid student email is required");
        }
        if (request.rollNo() == null || request.rollNo() <= 0) {
            throw new BadRequestException("Student roll number must be greater than 0");
        }
        if (request.subject() == null || request.subject().isBlank()) {
            throw new BadRequestException("Student subject is required");
        }
    }
}
