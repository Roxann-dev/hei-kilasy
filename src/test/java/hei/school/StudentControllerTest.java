package hei.school;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** Characterization tests for the two student endpoints. */
class StudentControllerTest {

    private JdbcTemplate jdbc;
    private GradeReport report;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        jdbc = mock(JdbcTemplate.class);
        report = mock(GradeReport.class);
        StudentController controller = new StudentController();
        ReflectionTestUtils.setField(controller, "jdbcTemplate", jdbc);
        ReflectionTestUtils.setField(controller, "gradeReport", report);
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void listReturnsTheRawStudentRows() throws Exception {
        when(jdbc.queryForList(anyString())).thenReturn(List.of(Map.of(
                "id", 1L, "reference", "STD24001", "full_name", "Alice",
                "email", "alice@etu.kilasy.test", "phone", "+261 34 00 000 01", "cohort", "L3-A")));

        mvc.perform(get("/students"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reference").value("STD24001"))
                .andExpect(jsonPath("$[0].full_name").value("Alice"))
                .andExpect(jsonPath("$[0].cohort").value("L3-A"));
    }

    @Test
    void transcriptReturnsTheReport() throws Exception {
        when(report.build(2L)).thenReturn(Map.of("student", "Bob", "reference", "STD24002"));

        mvc.perform(get("/students/2/transcript"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.student").value("Bob"))
                .andExpect(jsonPath("$.reference").value("STD24002"));
    }

    @Test
    void transcriptOfAnUnknownStudentIs404() throws Exception {
        when(report.build(99L)).thenReturn(null);

        mvc.perform(get("/students/99/transcript"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Étudiant introuvable"));
    }
}
