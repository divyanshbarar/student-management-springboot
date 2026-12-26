package com.divyansh.StudentManagement.mapper;

import com.divyansh.StudentManagement.dto.StudentRequest;
import com.divyansh.StudentManagement.dto.StudentResponse;
import com.divyansh.StudentManagement.entity.Student;

public final class StudentMapper {

    private StudentMapper() {
    }

    public static Student toEntity(StudentRequest request) {
        Student student = new Student();
        student.setName(request.name().trim());
        student.setAge(request.age());
        student.setEmail(request.email().trim().toLowerCase());
        student.setRollNo(request.rollNo());
        student.setSubject(request.subject().trim());
        student.setDeleted(false);
        student.setDeletedAt(null);
        return student;
    }

    public static void updateEntity(Student existing, StudentRequest request) {
        existing.setName(request.name().trim());
        existing.setAge(request.age());
        existing.setEmail(request.email().trim().toLowerCase());
        existing.setRollNo(request.rollNo());
        existing.setSubject(request.subject().trim());
    }

    public static StudentResponse toResponse(Student student) {
        return new StudentResponse(
                student.getId(),
                student.getName(),
                student.getAge(),
                student.getEmail(),
                student.getRollNo(),
                student.getSubject()
        );
    }
}
