package hei.school.application;

import java.time.LocalDateTime;

/** Outcome of starting a timed exercise. */
public record StartResult(long exerciseId, long studentId, LocalDateTime startedAt,
                          int durationMinutes, LocalDateTime endsAt, boolean first) {
}
