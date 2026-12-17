package hei.school;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import hei.school.application.StudentRepository;
import hei.school.domain.Student;

/** Characterization tests for the two student endpoints. */
class StudentControllerTest {

    private StudentRepository students;
    private GradeReport report;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        students = mock(StudentRepository.class);
        report = mock(GradeReport.class);
        StudentController controller = new StudentController();
        ReflectionTestUtils.setField(controller, "students", students);
        ReflectionTestUtils.setField(controller, "gradeReport", report);
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void listReturnsTheRawStudentRows() throws Exception {
        when(students.findAll()).thenReturn(List.of(new Student(1L, "STD24001", "Alice",
                "alice@etu.kilasy.test", "+261 34 00 000 01", "L3-A")));

        mvc.perform(get("/students"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reference").value("STD24001"))
                .andExpect(jsonPath("$[0].full_name").value("Alice"))
                .andExpect(jsonPath("$[0].cohort").value("L3-A"));
    }

    @Test
    void transcriptReturnsTheReport() throws Exception {
        when(report.build(2L)).thenReturn(Optional.of(Map.of("student", "Bob", "reference", "STD24002")));

        mvc.perform(get("/students/2/transcript"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.student").value("Bob"))
                .andExpect(jsonPath("$.reference").value("STD24002"));
    }

    @Test
    void transcriptOfAnUnknownStudentIs404() throws Exception {
        when(report.build(99L)).thenReturn(Optional.empty());

        mvc.perform(get("/students/99/transcript"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Étudiant introuvable"));
    }
}
