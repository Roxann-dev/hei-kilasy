package hei.school.infrastructure;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import hei.school.application.StudentRepository;
import hei.school.domain.Student;

/** Adapter: the only place that maps a student row. */
@Repository
public class JdbcStudentRepository implements StudentRepository {

    private final JdbcTemplate jdbcTemplate;

    public JdbcStudentRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<Student> findAll() {
        return jdbcTemplate.query("SELECT id, reference, full_name, email, phone, cohort FROM student ORDER BY full_name",
                (rs, i) -> new Student(rs.getLong("id"), rs.getString("reference"), rs.getString("full_name"),
                        rs.getString("email"), rs.getString("phone"), rs.getString("cohort")));
    }

    @Override
    public Optional<Student> findById(long id) {
        return jdbcTemplate.query("SELECT id, reference, full_name, email, phone, cohort FROM student WHERE id = ?",
                (rs, i) -> new Student(rs.getLong("id"), rs.getString("reference"), rs.getString("full_name"),
                        rs.getString("email"), rs.getString("phone"), rs.getString("cohort")), id)
                .stream().findFirst();
    }
}
