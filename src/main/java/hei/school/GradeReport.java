package hei.school;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import hei.school.application.StudentRepository;
import hei.school.application.SubmissionRepository;
import hei.school.application.TranscriptRow;
import hei.school.domain.GradeRules;
import hei.school.domain.Student;
import hei.school.domain.SubmissionWindow;

/**
 * Grade transcript of a student.
 */
@Component
public class GradeReport {

    @Autowired
    private StudentRepository students;

    @Autowired
    private SubmissionRepository submissions;

    public Optional<Map<String, Object>> build(long studentId) {
        Optional<Student> found = students.findById(studentId);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        Student student = found.get();
        List<TranscriptRow> rows = submissions.findForTranscript(studentId);

        List<Map<String, Object>> lines = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        int graded = 0;
        for (TranscriptRow row : rows) {
            Map<String, Object> line = new LinkedHashMap<>();
            SubmissionWindow window = row.exercise().window();
            line.put("exercise", row.exercise().title());
            line.put("deadline", window.deadline());
            if (window.isTimed()) {
                line.put("durationMinutes", window.durationMinutes());
            }

            if (row.submissionId() == null) {
                if (window.hasDeadline() && window.deadline().isBefore(LocalDate.now())) {
                    line.put("status", "NON RENDU");
                } else {
                    line.put("status", "À RENDRE");
                }
                line.put("grade", null);
            } else {
                LocalDateTime submittedAt = row.submittedAt();
                line.put("submittedAt", submittedAt);
                line.put("late", window.isLate(submittedAt));
                if (window.isTimed() && row.startedAt() != null) {
                    line.put("timeUsedMinutes", Duration.between(row.startedAt(), submittedAt).toMinutes());
                }
                if (row.rawPoints() == null) {
                    line.put("status", "EN ATTENTE DE CORRECTION");
                    line.put("grade", null);
                } else {
                    BigDecimal grade = GradeRules.penalizedGrade(row.rawPoints(),
                            BigDecimal.valueOf(row.exercise().maxPoints()), window, submittedAt);
                    line.put("status", "CORRIGÉ");
                    line.put("grade", grade);
                    line.put("feedback", row.feedback());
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
        return Optional.of(report);
    }
}
