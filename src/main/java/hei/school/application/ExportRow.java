package hei.school.application;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import hei.school.domain.Exercise;
import hei.school.domain.Student;

/** One line of the registrar's CSV export. */
public record ExportRow(Student student, Exercise exercise, LocalDateTime submittedAt, BigDecimal rawPoints) {
}
