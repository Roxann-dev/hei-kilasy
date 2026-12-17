package hei.school;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import hei.school.application.StudentRepository;
import hei.school.domain.Student;

@RestController
public class StudentController {

    @Autowired
    private StudentRepository students;

    @Autowired
    private GradeReport gradeReport;

    @GetMapping("/students")
    public List<Map<String, Object>> list() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Student student : students.findAll()) {
            // Keep the historical snake_case keys: the response is part of the contract.
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", student.id());
            row.put("reference", student.reference());
            row.put("full_name", student.fullName());
            row.put("email", student.email());
            row.put("phone", student.phone());
            row.put("cohort", student.cohort());
            result.add(row);
        }
        return result;
    }

    @GetMapping("/students/{id}/transcript")
    public ResponseEntity<?> transcript(@PathVariable long id) {
        Map<String, Object> report = gradeReport.build(id);
        if (report == null) {
            return ResponseEntity.status(404).body(Map.of("error", "Étudiant introuvable"));
        }
        return ResponseEntity.ok(report);
    }
}
