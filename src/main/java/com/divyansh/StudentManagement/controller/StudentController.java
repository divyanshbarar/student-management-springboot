package com.divyansh.StudentManagement.controller;

import com.divyansh.StudentManagement.dto.StudentRequest;
import com.divyansh.StudentManagement.dto.StudentResponse;
import com.divyansh.StudentManagement.service.StudentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    // Create student
    @PostMapping
    public ResponseEntity<StudentResponse> createStudent(@RequestBody StudentRequest request) {
        StudentResponse createdStudent = studentService.createStudent(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdStudent);
    }

    // Read all active students
    @GetMapping
    public ResponseEntity<List<StudentResponse>> getAllStudents() {
        return ResponseEntity.ok(studentService.getAllStudents());
    }

    // Read all soft-deleted students
    @GetMapping("/deleted")
    public ResponseEntity<List<StudentResponse>> getDeletedStudents() {
        return ResponseEntity.ok(studentService.getDeletedStudents());
    }

    // Read single active student by ID
    @GetMapping("/{id}")
    public ResponseEntity<StudentResponse> getStudentById(@PathVariable Long id) {
        return ResponseEntity.ok(studentService.getStudentById(id));
    }

    // Update student
    @PutMapping("/{id}")
    public ResponseEntity<StudentResponse> updateStudent(@PathVariable Long id, @RequestBody StudentRequest request) {
        return ResponseEntity.ok(studentService.updateStudent(id, request));
    }

    // Soft delete student (marks deleted = true, keeps row in DB)
    @DeleteMapping("/{id}/soft")
    public ResponseEntity<Map<String, String>> softDeleteStudent(@PathVariable Long id) {
        studentService.softDeleteStudent(id);
        return ResponseEntity.ok(Map.of("message", "Student soft-deleted successfully with id: " + id));
    }

    // Restore soft-deleted student
    @PatchMapping("/{id}/restore")
    public ResponseEntity<StudentResponse> restoreStudent(@PathVariable Long id) {
        return ResponseEntity.ok(studentService.restoreStudent(id));
    }

    // Hard delete student (permanently removes row from DB)
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteStudent(@PathVariable Long id) {
        studentService.deleteStudent(id);
        return ResponseEntity.ok(Map.of("message", "Student permanently deleted with id: " + id));
    }
}
