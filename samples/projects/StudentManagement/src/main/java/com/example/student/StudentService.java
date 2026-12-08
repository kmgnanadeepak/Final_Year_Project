package com.example.student;

import java.util.List;
import java.util.Optional;

public class StudentService {
    private final StudentRepository repository;

    public StudentService(StudentRepository repository) {
        this.repository = repository;
    }

    public StudentDTO createStudent(StudentDTO dto) {
        if (repository.existsByEmail(dto.getEmail())) {
            throw new IllegalArgumentException("Student with email " + dto.getEmail() + " already exists");
        }
        Student student = new Student(dto.getName(), dto.getEmail(), dto.getAge());
        Student saved = repository.save(student);
        return new StudentDTO(saved.getName(), saved.getEmail(), saved.getAge());
    }

    public Optional<StudentDTO> getStudentById(Long id) {
        return repository.findById(id).map(s -> new StudentDTO(s.getName(), s.getEmail(), s.getAge()));
    }

    public List<StudentDTO> getAllStudents() {
        return repository.findAll().stream()
                .map(s -> new StudentDTO(s.getName(), s.getEmail(), s.getAge()))
                .toList();
    }

    public void deleteStudent(Long id) {
        if (!repository.findById(id).isPresent()) {
            throw new IllegalArgumentException("Student with id " + id + " not found");
        }
        repository.deleteById(id);
    }
}
