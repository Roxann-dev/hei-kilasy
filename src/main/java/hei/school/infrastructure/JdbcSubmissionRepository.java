package hei.school.infrastructure;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import hei.school.application.ExportRow;
import hei.school.application.SubmissionRecord;
import hei.school.application.SubmissionRepository;
import hei.school.application.TranscriptRow;
import hei.school.domain.Exercise;
import hei.school.domain.Student;

/** Adapter: the only place that maps submission, exercise and student rows. */
@Repository
public class JdbcSubmissionRepository implements SubmissionRepository {

    // Trailing commas make the groups safe to concatenate in any order.
    private static final String EXERCISE_COLUMNS =
            "e.id AS exercise_id, e.teacher_id, e.title AS exercise_title, e.description, e.max_points, "
                    + "e.deadline, e.duration_minutes, ";
    private static final String STUDENT_COLUMNS =
            "st.reference, st.full_name, st.email, st.phone, st.cohort, ";

    private static final String SELECT =
            "SELECT s.id AS submission_id, s.student_id, s.content, s.repo_url, s.submitted_at, s.raw_points, s.feedback, "
                    + EXERCISE_COLUMNS + STUDENT_COLUMNS
                    + "FROM submission s JOIN exercise e ON e.id = s.exercise_id "
                    + "JOIN student st ON st.id = s.student_id ";

    private static final RowMapper<SubmissionRecord> MAPPER = (rs, i) -> {
        Exercise exercise = exercise(rs);
        Student student = student(rs);
        return new SubmissionRecord(rs.getLong("submission_id"), exercise, student, rs.getString("content"),
                rs.getString("repo_url"), timestamp(rs, "submitted_at"), rs.getBigDecimal("raw_points"),
                rs.getString("feedback"));
    };

    private final JdbcTemplate jdbcTemplate;

    public JdbcSubmissionRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<SubmissionRecord> findById(long id) {
        List<SubmissionRecord> rows = jdbcTemplate.query(SELECT + "WHERE s.id = ?", MAPPER, id);
        return rows.stream().findFirst();
    }

    @Override
    public boolean existsFor(long exerciseId, long studentId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM submission WHERE exercise_id = ? AND student_id = ?",
                Integer.class, exerciseId, studentId);
        return count != null && count > 0;
    }

    @Override
    public long save(long exerciseId, long studentId, String content, String repoUrl, LocalDateTime submittedAt) {
        return jdbcTemplate.queryForObject(
                "INSERT INTO submission (exercise_id, student_id, content, repo_url, submitted_at) "
                        + "VALUES (?, ?, ?, ?, ?) RETURNING id",
                Long.class, exerciseId, studentId, content, repoUrl, Timestamp.valueOf(submittedAt));
    }

    @Override
    public void saveGrade(long id, BigDecimal rawPoints, String feedback) {
        jdbcTemplate.update("UPDATE submission SET raw_points = ?, feedback = ?, graded_at = now() WHERE id = ?",
                rawPoints, feedback, id);
    }

    @Override
    public List<TranscriptRow> findForTranscript(long studentId) {
        String sql = "SELECT " + EXERCISE_COLUMNS + "s.id AS submission_id, s.submitted_at, s.raw_points, s.feedback, "
                + "es.started_at FROM exercise e "
                + "LEFT JOIN submission s ON s.exercise_id = e.id AND s.student_id = ? "
                + "LEFT JOIN exercise_start es ON es.exercise_id = e.id AND es.student_id = ? "
                + "ORDER BY e.deadline";
        return jdbcTemplate.query(sql, (rs, i) -> new TranscriptRow(exercise(rs),
                (Long) rs.getObject("submission_id"), timestamp(rs, "submitted_at"),
                rs.getBigDecimal("raw_points"), rs.getString("feedback"), timestamp(rs, "started_at")),
                studentId, studentId);
    }

    @Override
    public List<ExportRow> findAllForExport() {
        // Reuse the same column constants as SELECT: student(rs) reads every STUDENT_COLUMNS field.
        String sql = "SELECT s.student_id, " + STUDENT_COLUMNS + EXERCISE_COLUMNS
                + "s.submitted_at, s.raw_points FROM submission s "
                + "JOIN student st ON st.id = s.student_id JOIN exercise e ON e.id = s.exercise_id "
                + "ORDER BY st.full_name, e.deadline";
        return jdbcTemplate.query(sql, (rs, i) -> new ExportRow(student(rs), exercise(rs),
                timestamp(rs, "submitted_at"), rs.getBigDecimal("raw_points")));
    }

    private static Exercise exercise(ResultSet rs) throws SQLException {
        Date deadline = rs.getDate("deadline");
        int duration = rs.getInt("duration_minutes");
        Integer durationMinutes = rs.wasNull() ? null : duration;
        return new Exercise(rs.getLong("exercise_id"), rs.getLong("teacher_id"), rs.getString("exercise_title"),
                rs.getString("description"), rs.getDouble("max_points"),
                deadline == null ? null : deadline.toLocalDate(), durationMinutes);
    }

    private static Student student(ResultSet rs) throws SQLException {
        return new Student(rs.getLong("student_id"), rs.getString("reference"), rs.getString("full_name"),
                rs.getString("email"), rs.getString("phone"), rs.getString("cohort"));
    }

    private static LocalDateTime timestamp(ResultSet rs, String column) throws SQLException {
        Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toLocalDateTime();
    }
}
