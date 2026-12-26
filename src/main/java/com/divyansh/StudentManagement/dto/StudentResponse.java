package com.divyansh.StudentManagement.dto;

public record StudentResponse(
        Long id,
        String name,
        int age,
        String email,
        int rollNo,
        String subject
) {
}
