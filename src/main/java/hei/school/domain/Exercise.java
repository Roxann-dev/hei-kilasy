package hei.school.domain;

import java.time.LocalDate;

/** Immutable exercise value. The submission window is derived, never stored twice. */
public record Exercise(Long id, Long teacherId, String title, String description,
                       double maxPoints, LocalDate deadline, Integer durationMinutes) {

    public SubmissionWindow window() {
        return new SubmissionWindow(deadline, durationMinutes);
    }
}
