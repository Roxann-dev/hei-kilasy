package hei.school;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import hei.school.application.StudentRepository;
import hei.school.application.SubmissionRepository;
import hei.school.application.TranscriptRow;
import hei.school.domain.Exercise;
import hei.school.domain.Student;

/** Characterization test for the transcript, which had no test at all. */
class GradeReportTest {

    private StudentRepository students;
    private SubmissionRepository submissions;
    private GradeReport report;

    @BeforeEach
    void setUp() {
        students = mock(StudentRepository.class);
        submissions = mock(SubmissionRepository.class);
        report = new GradeReport();
        ReflectionTestUtils.setField(report, "students", students);
        ReflectionTestUtils.setField(report, "submissions", submissions);
    }

    @Test
    void transcriptFreezesStatusesGradesAndAverage() {
        when(students.findById(2L)).thenReturn(Optional.of(new Student(2L, "STD24002", "Bob",
                "bob@etu.kilasy.test", "+261 34 00 000 02", "L3-A")));

        when(submissions.findForTranscript(2L)).thenReturn(List.of(
                line("Tri à bulles", "2026-11-10", null, 20, 2L, "2026-11-11 02:00:00", "16", "Bon travail.", null),
                line("Pile et file", "2026-11-14", null, 10, 7L, "2026-11-15 08:40:00", null, null, null),
                line("Requêtes SQL avec jointures", "2027-01-15", null, 40, null, null, null, null, null),
                line("Quiz Java", null, 30, 20, null, null, null, null, null)));

        Map<String, Object> result = report.build(2L).orElseThrow();

        assertEquals("STD24002", result.get("reference"));
        assertEquals("Bob", result.get("student"));
        assertEquals("bob@etu.kilasy.test", result.get("email"));
        assertEquals("L3-A", result.get("cohort"));
        assertEquals(new BigDecimal("14.40"), result.get("average"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> lines = (List<Map<String, Object>>) result.get("exercises");
        assertEquals(4, lines.size());
        assertEquals("CORRIGÉ", lines.get(0).get("status"));
        assertEquals(new BigDecimal("14.4"), lines.get(0).get("grade"));
        assertEquals(true, lines.get(0).get("late"));
        assertEquals("EN ATTENTE DE CORRECTION", lines.get(1).get("status"));
        assertEquals(null, lines.get(1).get("grade"));
        assertEquals("À RENDRE", lines.get(2).get("status"));
        assertEquals("À RENDRE", lines.get(3).get("status"));
        assertEquals(30, lines.get(3).get("durationMinutes"));
    }

    @Test
    void unknownStudentReturnsAnEmptyOptional() {
        when(students.findById(99L)).thenReturn(Optional.empty());

        assertEquals(Optional.empty(), report.build(99L));
    }

    private static TranscriptRow line(String title, String deadline, Integer duration, double maxPoints,
                                      Long submissionId, String submittedAt, String rawPoints,
                                      String feedback, String startedAt) {
        Exercise exercise = new Exercise(1L, 1L, title, null, maxPoints,
                deadline == null ? null : LocalDate.parse(deadline), duration);
        return new TranscriptRow(exercise, submissionId,
                submittedAt == null ? null : Timestamp.valueOf(submittedAt).toLocalDateTime(),
                rawPoints == null ? null : new BigDecimal(rawPoints), feedback,
                startedAt == null ? null : Timestamp.valueOf(startedAt).toLocalDateTime());
    }
}
