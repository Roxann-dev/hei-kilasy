package hei.school.infrastructure;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

/** Guards the SQL/mapper contract that a live run showed could silently break the CSV export. */
class JdbcSubmissionRepositoryTest {

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Test
    void exportSelectsEveryColumnItsMappersRead() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.query(anyString(), any(RowMapper.class))).thenReturn(List.of());

        new JdbcSubmissionRepository(jdbc).findAllForExport();

        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(jdbc).query(sql.capture(), any(RowMapper.class));
        for (String column : List.of("student_id", "reference", "full_name", "email", "phone", "cohort",
                "exercise_id", "teacher_id", "exercise_title", "description", "max_points", "deadline",
                "duration_minutes", "submitted_at", "raw_points")) {
            assertTrue(sql.getValue().contains(column), "missing column " + column + " in " + sql.getValue());
        }
        // A missing comma between the two column groups is valid for a Java string but not for SQL.
        assertFalse(sql.getValue().contains("cohort e."), "missing comma between column groups");
    }
}
