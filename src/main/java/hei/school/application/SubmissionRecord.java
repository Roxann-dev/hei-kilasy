package hei.school.application;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import hei.school.domain.Exercise;
import hei.school.domain.Student;

/** A submission with the exercise and student needed to display or grade it. */
public record SubmissionRecord(long id, Exercise exercise, Student student, String content, String repoUrl,
                               LocalDateTime submittedAt, BigDecimal rawPoints, String feedback) {
}
