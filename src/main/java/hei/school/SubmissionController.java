package hei.school;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import hei.school.application.ApplicationException;
import hei.school.application.GradeResult;
import hei.school.application.GradeSubmission;
import hei.school.application.StudentRepository;
import hei.school.application.SubmissionRecord;
import hei.school.application.SubmissionRepository;
import hei.school.application.SubmitExercise;
import hei.school.application.SubmitResult;
import hei.school.domain.GradeRules;
import hei.school.domain.SubmissionWindow;

@RestController
public class SubmissionController {

    @Autowired
    private SubmissionRepository submissions;

    @Autowired
    private SubmitExercise submitExercise;

    @Autowired
    private GradeSubmission gradeSubmission;

    @Autowired
    private StudentRepository students;

    @PostMapping("/exercises/{id}/submissions")
    public ResponseEntity<?> submit(@PathVariable long id, @RequestBody Map<String, Object> body) {
        if (body.get("studentId") == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "studentId est obligatoire"));
        }
        long studentId = ((Number) body.get("studentId")).longValue();
        String content = (String) body.get("content");
        String repoUrl = (String) body.get("repoUrl");
        try {
            SubmitResult result = submitExercise.submit(id, studentId, content, repoUrl);
            Map<String, Object> response = new HashMap<>();
            response.put("id", result.id());
            response.put("submittedAt", result.submittedAt());
            response.put("late", result.late());
            response.put("message", result.late() ? "Soumission enregistrée, mais en retard" : "Soumission enregistrée");
            return ResponseEntity.status(201).body(response);
        } catch (ApplicationException e) {
            return error(e);
        }
    }

    @GetMapping("/submissions/{id}")
    public ResponseEntity<?> get(@PathVariable long id) {
        Optional<SubmissionRecord> found = submissions.findById(id);
        if (found.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("error", "Soumission introuvable"));
        }
        SubmissionRecord submission = found.get();
        SubmissionWindow window = submission.exercise().window();
        Map<String, Object> result = new HashMap<>();
        result.put("id", submission.id());
        result.put("exercise", submission.exercise().title());
        result.put("studentId", submission.student().id());
        result.put("content", submission.content());
        result.put("repoUrl", submission.repoUrl());
        result.put("submittedAt", submission.submittedAt());
        result.put("late", window.isLate(submission.submittedAt()));
        if (submission.rawPoints() != null) {
            result.put("rawPoints", submission.rawPoints().doubleValue());
            result.put("grade", GradeRules.penalizedGrade(submission.rawPoints(),
                    BigDecimal.valueOf(submission.exercise().maxPoints()), window, submission.submittedAt()).doubleValue());
            result.put("feedback", submission.feedback());
        }
        return ResponseEntity.ok(result);
    }

    @PutMapping("/submissions/{id}/grade")
    public ResponseEntity<?> grade(@PathVariable long id, @RequestBody Map<String, Object> body) {
        BigDecimal points = body.get("points") == null
                ? null : BigDecimal.valueOf(((Number) body.get("points")).doubleValue());
        String feedback = (String) body.get("feedback");
        try {
            GradeResult result = gradeSubmission.grade(id, points, feedback);
            Map<String, Object> response = new HashMap<>();
            response.put("id", result.id());
            response.put("rawPoints", result.rawPoints());
            response.put("maxPoints", result.maxPoints());
            response.put("grade", result.grade());
            response.put("late", result.late());
            response.put("feedback", result.feedback());
            return ResponseEntity.ok(response);
        } catch (ApplicationException e) {
            return error(e);
        }
    }

    private ResponseEntity<?> error(ApplicationException e) {
        return switch (e.kind()) {
            case BAD_REQUEST -> ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
            case NOT_FOUND -> ResponseEntity.status(404).body(Map.of("error", e.getMessage()));
            case CONFLICT -> ResponseEntity.status(409).body(Map.of("error", e.getMessage()));
            case UNPROCESSABLE -> ResponseEntity.status(422).body(Map.of("error", e.getMessage()));
        };
    }
}
