package hei.school.application;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import hei.school.domain.Exercise;

/** One line of a student's transcript: the exercise and what the student did on it. */
public record TranscriptRow(Exercise exercise, Long submissionId, LocalDateTime submittedAt,
                            BigDecimal rawPoints, String feedback, LocalDateTime startedAt) {
}
