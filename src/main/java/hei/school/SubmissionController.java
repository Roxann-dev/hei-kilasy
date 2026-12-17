package hei.school;

import java.math.BigDecimal;
import java.time.LocalDateTime;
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

import hei.school.application.ExerciseRepository;
import hei.school.application.GradeNotifications;
import hei.school.application.GradePublished;
import hei.school.application.StudentRepository;
import hei.school.application.SubmissionRecord;
import hei.school.application.SubmissionRepository;
import hei.school.domain.Exercise;
import hei.school.domain.GradeRules;
import hei.school.domain.SubmissionWindow;

@RestController
public class SubmissionController {

    @Autowired
    private ExerciseRepository exerciseRepository;

    @Autowired
    private SubmissionRepository submissions;

    @Autowired
    private GradeNotifications gradeNotifications;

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
        if ((content == null || content.isBlank()) && (repoUrl == null || repoUrl.isBlank())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Il faut du code ou un lien vers un dépôt GitHub"));
        }
        if (repoUrl != null && !repoUrl.isBlank() && !repoUrl.startsWith("https://github.com/")) {
            return ResponseEntity.badRequest().body(Map.of("error", "Le lien doit pointer vers GitHub"));
        }

        Optional<Exercise> exercise = exerciseRepository.findById(id);
        if (exercise.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("error", "Exercice introuvable"));
        }
        if (students.findById(studentId).isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("error", "Étudiant introuvable"));
        }
        if (submissions.existsFor(id, studentId)) {
            return ResponseEntity.status(409).body(Map.of("error", "Cet étudiant a déjà soumis cet exercice"));
        }

        SubmissionWindow window = exercise.get().window();
        LocalDateTime now = LocalDateTime.now();
        if (window.isTimed()) {
            Optional<LocalDateTime> startedAt = exerciseRepository.findStart(id, studentId);
            if (startedAt.isEmpty()) {
                return ResponseEntity.status(422).body(Map.of("error",
                        "Cet exercice est minuté : démarrez-le avec POST /exercises/" + id + "/start avant de soumettre"));
            }
            if (window.isTimeOver(startedAt.get(), now)) {
                return ResponseEntity.status(422).body(Map.of("error",
                        "Temps écoulé : l'exercice durait " + window.durationMinutes() + " minutes et a été démarré à "
                                + startedAt.get()));
            }
        }
        boolean late = window.isLate(now);

        long submissionId = submissions.save(id, studentId, content, repoUrl, now);

        Map<String, Object> result = new HashMap<>();
        result.put("id", submissionId);
        result.put("submittedAt", now);
        result.put("late", late);
        result.put("message", late ? "Soumission enregistrée, mais en retard" : "Soumission enregistrée");
        return ResponseEntity.status(201).body(result);
    }

    @GetMapping("/submissions/{id}")
    public ResponseEntity<?> get(@PathVariable long id) {
        Optional<SubmissionRecord> found = submissions.findById(id);
        if (found.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("error", "Soumission introuvable"));
        }
        SubmissionRecord submission = found.get();
        SubmissionWindow window = submission.exercise().window();
        LocalDateTime submittedAt = submission.submittedAt();

        Map<String, Object> result = new HashMap<>();
        result.put("id", submission.id());
        result.put("exercise", submission.exercise().title());
        result.put("studentId", submission.student().id());
        result.put("content", submission.content());
        result.put("repoUrl", submission.repoUrl());
        result.put("submittedAt", submittedAt);
        result.put("late", window.isLate(submittedAt));
        if (submission.rawPoints() != null) {
            result.put("rawPoints", submission.rawPoints().doubleValue());
            result.put("grade", GradeRules.penalizedGrade(submission.rawPoints(),
                    BigDecimal.valueOf(submission.exercise().maxPoints()), window, submittedAt).doubleValue());
            result.put("feedback", submission.feedback());
        }
        return ResponseEntity.ok(result);
    }

    @PutMapping("/submissions/{id}/grade")
    public ResponseEntity<?> grade(@PathVariable long id, @RequestBody Map<String, Object> body) {
        if (body.get("points") == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "points est obligatoire"));
        }
        double points = ((Number) body.get("points")).doubleValue();
        String feedback = (String) body.get("feedback");

        Optional<SubmissionRecord> found = submissions.findById(id);
        if (found.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("error", "Soumission introuvable"));
        }
        SubmissionRecord submission = found.get();
        double max = submission.exercise().maxPoints();
        if (points < 0 || points > max) {
            return ResponseEntity.badRequest().body(Map.of("error", "Les points doivent être entre 0 et " + max));
        }

        submissions.saveGrade(id, BigDecimal.valueOf(points), feedback);

        SubmissionWindow window = submission.exercise().window();
        LocalDateTime submittedAt = submission.submittedAt();
        boolean late = window.isLate(submittedAt);
        double grade = GradeRules.penalizedGrade(BigDecimal.valueOf(points), BigDecimal.valueOf(max),
                window, submittedAt).doubleValue();

        gradeNotifications.publish(new GradePublished(submission.student().fullName(), submission.student().email(),
                submission.student().phone(), submission.exercise().title(), grade, feedback));

        Map<String, Object> result = new HashMap<>();
        result.put("id", id);
        result.put("rawPoints", points);
        result.put("maxPoints", max);
        result.put("grade", grade);
        result.put("late", late);
        result.put("feedback", feedback);
        return ResponseEntity.ok(result);
    }
}
