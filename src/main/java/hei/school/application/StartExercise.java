package hei.school.application;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Service;

import hei.school.domain.Exercise;
import hei.school.domain.SubmissionWindow;

/** Use case: start the countdown of a timed exercise. A second call keeps the first start. */
@Service
public class StartExercise {

    private final ExerciseRepository exercises;
    private final StudentRepository students;

    public StartExercise(ExerciseRepository exercises, StudentRepository students) {
        this.exercises = exercises;
        this.students = students;
    }

    public StartResult start(long exerciseId, long studentId) {
        Exercise exercise = exercises.findById(exerciseId)
                .orElseThrow(() -> new ApplicationException(ErrorKind.NOT_FOUND, "Exercice introuvable"));
        SubmissionWindow window = exercise.window();
        if (!window.isTimed()) {
            throw new ApplicationException(ErrorKind.BAD_REQUEST, "Cet exercice n'est pas minuté");
        }
        if (students.findById(studentId).isEmpty()) {
            throw new ApplicationException(ErrorKind.NOT_FOUND, "Étudiant introuvable");
        }

        Optional<LocalDateTime> alreadyStarted = exercises.findStart(exerciseId, studentId);
        boolean first = alreadyStarted.isEmpty();
        LocalDateTime startedAt = alreadyStarted.orElseGet(LocalDateTime::now);
        if (first) {
            exercises.start(exerciseId, studentId, startedAt);
        }
        return new StartResult(exerciseId, studentId, startedAt, window.durationMinutes(),
                window.endsAt(startedAt), first);
    }
}
