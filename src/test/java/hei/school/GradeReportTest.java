package hei.school;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

/** Characterization test for the transcript, which had no test at all. */
class GradeReportTest {

    private JdbcTemplate jdbc;
    private GradeReport report;

    @BeforeEach
    void setUp() {
        jdbc = mock(JdbcTemplate.class);
        report = new GradeReport();
        ReflectionTestUtils.setField(report, "jdbcTemplate", jdbc);
    }

    @Test
    void transcriptFreezesStatusesGradesAndAverage() {
        when(jdbc.queryForList(anyString(), eq(2L))).thenReturn(List.of(
                Map.of("reference", "STD24002", "full_name", "Bob", "email", "bob@etu.kilasy.test", "cohort", "L3-A")));

        when(jdbc.queryForList(anyString(), eq(2L), eq(2L))).thenReturn(List.of(
                line("Tri à bulles", "2026-11-10", null, "20", 2L, "2026-11-11 02:00:00", "16", "Bon travail.", null),
                line("Pile et file", "2026-11-14", null, "10", 7L, "2026-11-15 08:40:00", null, null, null),
                line("Requêtes SQL avec jointures", "2027-01-15", null, "40", null, null, null, null, null),
                line("Quiz Java", null, 30, "20", null, null, null, null, null)));

        Map<String, Object> result = report.build(2L);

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
    void unknownStudentReturnsNullToday() {
        when(jdbc.queryForList(anyString(), eq(99L))).thenReturn(List.of());

        assertEquals(null, report.build(99L));
    }

    private static Map<String, Object> line(String title, String deadline, Integer duration, String maxPoints,
                                            Long submissionId, String submittedAt, String rawPoints,
                                            String feedback, String startedAt) {
        Map<String, Object> row = new HashMap<>();
        row.put("title", title);
        row.put("deadline", deadline == null ? null : Date.valueOf(deadline));
        row.put("duration_minutes", duration);
        row.put("max_points", new BigDecimal(maxPoints));
        row.put("submission_id", submissionId);
        row.put("submitted_at", submittedAt == null ? null : Timestamp.valueOf(submittedAt));
        row.put("raw_points", rawPoints == null ? null : new BigDecimal(rawPoints));
        row.put("feedback", feedback);
        row.put("started_at", startedAt == null ? null : Timestamp.valueOf(startedAt));
        return row;
    }
}
