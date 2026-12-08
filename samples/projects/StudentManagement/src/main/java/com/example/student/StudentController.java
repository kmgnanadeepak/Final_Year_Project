package com.example.student;

import java.util.List;

public class StudentController {
    private final StudentService service;

    public StudentController(StudentService service) {
        this.service = service;
    }

    public StudentDTO create(StudentDTO dto) {
        return service.createStudent(dto);
    }

    public StudentDTO getById(Long id) {
        return service.getStudentById(id).orElse(null);
    }

    public List<StudentDTO> getAll() {
        return service.getAllStudents();
    }

    public void delete(Long id) {
        service.deleteStudent(id);
    }
}
