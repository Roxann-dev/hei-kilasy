package hei.school;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import hei.school.application.ExportRow;
import hei.school.application.SubmissionRepository;
import hei.school.domain.GradeRules;
import hei.school.domain.SubmissionWindow;

/**
 * Grades export for the registrar's office (opened in Excel, semicolon separator).
 */
@RestController
public class CsvExport {

    @Autowired
    private SubmissionRepository submissions;

    @GetMapping("/exports/grades.csv")
    public ResponseEntity<String> export() {
        List<ExportRow> rows = submissions.findAllForExport();

        StringBuilder csv = new StringBuilder();
        csv.append("reference;etudiant;email;promotion;exercice;echeance;soumis_le;en_retard;note_sur_20\n");
        for (ExportRow row : rows) {
            SubmissionWindow window = row.exercise().window();
            String note = "";
            if (row.rawPoints() != null) {
                note = GradeRules.penalizedGrade(row.rawPoints(),
                        BigDecimal.valueOf(row.exercise().maxPoints()), window, row.submittedAt())
                        .toPlainString().replace('.', ',');
            }
            csv.append(row.student().reference()).append(';')
                    .append(row.student().fullName()).append(';')
                    .append(row.student().email()).append(';')
                    .append(row.student().cohort()).append(';')
                    .append(row.exercise().title()).append(';')
                    .append(window.hasDeadline() ? window.deadline() : "").append(';')
                    .append(Timestamp.valueOf(row.submittedAt())).append(';')
                    .append(window.isLate(row.submittedAt()) ? "oui" : "non").append(';')
                    .append(note).append('\n');
        }

        return ResponseEntity.ok()
                .header("Content-Type", "text/csv; charset=UTF-8")
                .header("Content-Disposition", "attachment; filename=\"notes-kilasy.csv\"")
                .body(csv.toString());
    }
}
