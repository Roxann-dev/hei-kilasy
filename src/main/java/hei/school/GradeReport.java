package hei.school;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import hei.school.application.StudentRepository;
import hei.school.domain.GradeRules;
import hei.school.domain.Student;
import hei.school.domain.SubmissionWindow;
import hei.school.infrastructure.JdbcExerciseRepository;

/**
 * Grade transcript of a student.
 */
@Component
public class GradeReport {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private StudentRepository students;

    public Map<String, Object> build(long studentId) {
        Optional<Student> found = students.findById(studentId);
        if (found.isEmpty()) {
            return null;
        }
        Student student = found.get();

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT e.title, e.deadline, e.duration_minutes, e.max_points, s.id AS submission_id, s.submitted_at, s.raw_points, s.feedback, es.started_at "
                        + "FROM exercise e LEFT JOIN submission s ON s.exercise_id = e.id AND s.student_id = ? "
                        + "LEFT JOIN exercise_start es ON es.exercise_id = e.id AND es.student_id = ? "
                        + "ORDER BY e.deadline",
                studentId, studentId);

        List<Map<String, Object>> lines = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        int graded = 0;
        for (Map<String, Object> row : rows) {
            Map<String, Object> line = new LinkedHashMap<>();
            SubmissionWindow window = JdbcExerciseRepository.windowOf(row);
            line.put("exercise", row.get("title"));
            line.put("deadline", window.deadline());
            if (window.isTimed()) {
                line.put("durationMinutes", window.durationMinutes());
            }

            if (row.get("submission_id") == null) {
                if (window.hasDeadline() && window.deadline().isBefore(LocalDate.now())) {
                    line.put("status", "NON RENDU");
                } else {
                    line.put("status", "À RENDRE");
                }
                line.put("grade", null);
            } else {
                LocalDateTime submittedAt = ((Timestamp) row.get("submitted_at")).toLocalDateTime();
                line.put("submittedAt", submittedAt);
                line.put("late", window.isLate(submittedAt));
                if (window.isTimed() && row.get("started_at") != null) {
                    LocalDateTime startedAt = ((Timestamp) row.get("started_at")).toLocalDateTime();
                    line.put("timeUsedMinutes", java.time.Duration.between(startedAt, submittedAt).toMinutes());
                }
                if (row.get("raw_points") == null) {
                    line.put("status", "EN ATTENTE DE CORRECTION");
                    line.put("grade", null);
                } else {
                    BigDecimal raw = (BigDecimal) row.get("raw_points");
                    BigDecimal max = (BigDecimal) row.get("max_points");
                    BigDecimal grade = GradeRules.penalizedGrade(raw, max, window, submittedAt);
                    line.put("status", "CORRIGÉ");
                    line.put("grade", grade);
                    line.put("feedback", row.get("feedback"));
                    total = total.add(grade);
                    graded++;
                }
            }
            lines.add(line);
        }

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("reference", student.reference());
        report.put("student", student.fullName());
        report.put("email", student.email());
        report.put("cohort", student.cohort());
        report.put("exercises", lines);
        report.put("average", graded == 0 ? null : total.divide(new BigDecimal(graded), 2, RoundingMode.HALF_UP));
        return report;
    }
}
