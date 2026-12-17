package hei.school.infrastructure;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import hei.school.application.SubmissionRecord;
import hei.school.application.SubmissionRepository;
import hei.school.domain.Exercise;
import hei.school.domain.Student;

/** Adapter: the only place that maps a submission row, including its exercise and student. */
@Repository
public class JdbcSubmissionRepository implements SubmissionRepository {

    private static final String SELECT =
            "SELECT s.id AS submission_id, s.student_id, s.content, s.repo_url, s.submitted_at, s.raw_points, s.feedback, "
                    + "e.id AS exercise_id, e.teacher_id, e.title AS exercise_title, e.description, e.max_points, "
                    + "e.deadline, e.duration_minutes, "
                    + "st.reference, st.full_name, st.email, st.phone, st.cohort "
                    + "FROM submission s JOIN exercise e ON e.id = s.exercise_id "
                    + "JOIN student st ON st.id = s.student_id ";

    private static final RowMapper<SubmissionRecord> MAPPER = (rs, i) -> {
        Date deadline = rs.getDate("deadline");
        int duration = rs.getInt("duration_minutes");
        Integer durationMinutes = rs.wasNull() ? null : duration;
        Exercise exercise = new Exercise(rs.getLong("exercise_id"), rs.getLong("teacher_id"),
                rs.getString("exercise_title"), rs.getString("description"), rs.getDouble("max_points"),
                deadline == null ? null : deadline.toLocalDate(), durationMinutes);
        Student student = new Student(rs.getLong("student_id"), rs.getString("reference"),
                rs.getString("full_name"), rs.getString("email"), rs.getString("phone"), rs.getString("cohort"));
        Timestamp submittedAt = rs.getTimestamp("submitted_at");
        return new SubmissionRecord(rs.getLong("submission_id"), exercise, student, rs.getString("content"),
                rs.getString("repo_url"), submittedAt == null ? null : submittedAt.toLocalDateTime(),
                rs.getBigDecimal("raw_points"), rs.getString("feedback"));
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
}
