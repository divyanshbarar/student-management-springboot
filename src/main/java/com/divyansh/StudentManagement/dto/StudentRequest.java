package com.divyansh.StudentManagement.dto;

public record StudentRequest(
        String name,
        Integer age,
        String email,
        Integer rollNo,
        String subject
) {
}
