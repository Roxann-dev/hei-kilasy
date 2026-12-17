package hei.school.application;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;

import hei.school.domain.Exercise;
import hei.school.domain.SubmissionWindow;

/** Use case: a student submits code or a GitHub link for an exercise. */
@Service
public class SubmitExercise {

    private final ExerciseRepository exercises;
    private final StudentRepository students;
    private final SubmissionRepository submissions;

    public SubmitExercise(ExerciseRepository exercises, StudentRepository students,
                          SubmissionRepository submissions) {
        this.exercises = exercises;
        this.students = students;
        this.submissions = submissions;
    }

    public SubmitResult submit(long exerciseId, long studentId, String content, String repoUrl) {
        if ((content == null || content.isBlank()) && (repoUrl == null || repoUrl.isBlank())) {
            throw new ApplicationException(ErrorKind.BAD_REQUEST,
                    "Il faut du code ou un lien vers un dépôt GitHub");
        }
        if (repoUrl != null && !repoUrl.isBlank() && !repoUrl.startsWith("https://github.com/")) {
            throw new ApplicationException(ErrorKind.BAD_REQUEST, "Le lien doit pointer vers GitHub");
        }

        Exercise exercise = exercises.findById(exerciseId)
                .orElseThrow(() -> new ApplicationException(ErrorKind.NOT_FOUND, "Exercice introuvable"));
        if (students.findById(studentId).isEmpty()) {
            throw new ApplicationException(ErrorKind.NOT_FOUND, "Étudiant introuvable");
        }
        if (submissions.existsFor(exerciseId, studentId)) {
            throw new ApplicationException(ErrorKind.CONFLICT, "Cet étudiant a déjà soumis cet exercice");
        }

        SubmissionWindow window = exercise.window();
        LocalDateTime now = LocalDateTime.now();
        if (window.isTimed()) {
            LocalDateTime startedAt = exercises.findStart(exerciseId, studentId).orElseThrow(() ->
                    new ApplicationException(ErrorKind.UNPROCESSABLE,
                            "Cet exercice est minuté : démarrez-le avec POST /exercises/" + exerciseId + "/start avant de soumettre"));
            if (window.isTimeOver(startedAt, now)) {
                throw new ApplicationException(ErrorKind.UNPROCESSABLE,
                        "Temps écoulé : l'exercice durait " + window.durationMinutes()
                                + " minutes et a été démarré à " + startedAt);
            }
        }
        boolean late = window.isLate(now);

        long id = submissions.save(exerciseId, studentId, content, repoUrl, now);
        return new SubmitResult(id, now, late);
    }
}
