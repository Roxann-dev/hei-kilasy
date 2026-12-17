package hei.school;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import hei.school.application.ExerciseRepository;
import hei.school.application.GradeNotifications;
import hei.school.application.GradePublished;
import hei.school.application.StudentRepository;
import hei.school.domain.Student;

/** Characterization tests: they freeze the current HTTP behavior, including its oddities. */
class SubmissionControllerTest {

    private JdbcTemplate jdbc;
    private ExerciseRepository exercises;
    private GradeNotifications notifications;
    private StudentRepository students;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        jdbc = mock(JdbcTemplate.class);
        exercises = mock(ExerciseRepository.class);
        notifications = mock(GradeNotifications.class);
        students = mock(StudentRepository.class);
        SubmissionController controller = new SubmissionController();
        ReflectionTestUtils.setField(controller, "jdbcTemplate", jdbc);
        ReflectionTestUtils.setField(controller, "exerciseRepository", exercises);
        ReflectionTestUtils.setField(controller, "gradeNotifications", notifications);
        ReflectionTestUtils.setField(controller, "students", students);
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    private static Map<String, Object> submissionRow(long id, String title, String deadline, String maxPoints,
                                                     String submittedAt, String rawPoints, String feedback,
                                                     String fullName, String email, String phone) {
        Map<String, Object> row = new HashMap<>();
        row.put("id", id);
        row.put("student_id", 1L);
        row.put("title", title);
        row.put("deadline", Date.valueOf(deadline));
        row.put("duration_minutes", null);
        row.put("max_points", new BigDecimal(maxPoints));
        row.put("submitted_at", Timestamp.valueOf(submittedAt));
        row.put("raw_points", rawPoints == null ? null : new BigDecimal(rawPoints));
        row.put("feedback", feedback);
        row.put("content", "public class A {}");
        row.put("repo_url", null);
        if (fullName != null) {
            row.put("full_name", fullName);
            row.put("email", email);
            row.put("phone", phone);
        }
        return row;
    }

    private static Exercise exercise(LocalDate deadline, Integer durationMinutes) {
        Exercise exercise = new Exercise();
        exercise.setId(4L);
        exercise.setDeadline(deadline);
        exercise.setDurationMinutes(durationMinutes);
        exercise.setMaxPoints(20);
        return exercise;
    }

    @Test
    void detailOfGradedSubmissionIsNotPenalized() throws Exception {
        when(jdbc.queryForList(anyString(), eq(1L))).thenReturn(List.of(
                submissionRow(1, "Tri à bulles", "2026-11-10", "20", "2026-11-09 18:00:00",
                        "16", "Correct", null, null, null)));

        mvc.perform(get("/submissions/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grade").value(16.0))
                .andExpect(jsonPath("$.rawPoints").value(16.0))
                .andExpect(jsonPath("$.late").value(false))
                .andExpect(jsonPath("$.feedback").value("Correct"));
    }

    @Test
    void detailOfLateSubmissionUsesOneStartedDay() throws Exception {
        when(jdbc.queryForList(anyString(), eq(2L))).thenReturn(List.of(
                submissionRow(2, "Tri à bulles", "2026-11-10", "20", "2026-11-11 02:00:00",
                        "16", "Bon travail.", null, null, null)));

        mvc.perform(get("/submissions/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grade").value(14.4))
                .andExpect(jsonPath("$.late").value(true));
    }

    @Test
    void detailOfEmmaSubmissionRoundsHalfUpToThirteenPointEight() throws Exception {
        when(jdbc.queryForList(anyString(), eq(11L))).thenReturn(List.of(
                submissionRow(11, "Requêtes SQL avec jointures", "2026-11-17", "40", "2026-11-17 18:30:00",
                        "27.5", "Attention aux jointures externes.", null, null, null)));

        mvc.perform(get("/submissions/11"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grade").value(13.8))
                .andExpect(jsonPath("$.late").value(false));
    }

    @Test
    void detailOfUnknownSubmissionIs404() throws Exception {
        when(jdbc.queryForList(anyString(), eq(99L))).thenReturn(List.of());

        mvc.perform(get("/submissions/99")).andExpect(status().isNotFound());
    }

    @Test
    void gradingPublishesOneEventAndReturnsEighteen() throws Exception {
        when(jdbc.queryForList(anyString(), eq(7L))).thenReturn(List.of(
                submissionRow(7, "Pile et file", "2026-11-14", "10", "2026-11-15 08:40:00",
                        null, null, "Bob", "bob@etu.kilasy.test", "+261 34 00 000 02")));
        when(jdbc.update(anyString(), any(), any(), any())).thenReturn(1);

        mvc.perform(put("/submissions/7/grade")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"points\": 10, \"feedback\": \"Bien\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grade").value(18.0))
                .andExpect(jsonPath("$.rawPoints").value(10.0))
                .andExpect(jsonPath("$.maxPoints").value(10.0))
                .andExpect(jsonPath("$.late").value(true))
                .andExpect(jsonPath("$.feedback").value("Bien"));

        ArgumentCaptor<GradePublished> captor = ArgumentCaptor.forClass(GradePublished.class);
        verify(notifications).publish(captor.capture());
        GradePublished published = captor.getValue();
        assertEquals("Bob", published.studentName());
        assertEquals("bob@etu.kilasy.test", published.email());
        assertEquals("+261 34 00 000 02", published.phone());
        assertEquals("Pile et file", published.exerciseTitle());
        assertEquals(18.0, published.grade());
        assertEquals("Bien", published.feedback());
    }

    @Test
    void gradingWithoutPointsIs400AndPublishesNothing() throws Exception {
        mvc.perform(put("/submissions/7/grade")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"feedback\": \"Bien\"}"))
                .andExpect(status().isBadRequest());

        verify(notifications, never()).publish(any());
    }

    @Test
    void gradingAboveTheScaleIs400AndPublishesNothing() throws Exception {
        when(jdbc.queryForList(anyString(), eq(7L))).thenReturn(List.of(
                submissionRow(7, "Pile et file", "2026-11-14", "10", "2026-11-15 08:40:00",
                        null, null, "Bob", "bob@etu.kilasy.test", "+261 34 00 000 02")));

        mvc.perform(put("/submissions/7/grade")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"points\": 11}"))
                .andExpect(status().isBadRequest());

        verify(notifications, never()).publish(any());
    }

    @Test
    void submittingWithoutCodeOrLinkIs400() throws Exception {
        mvc.perform(post("/exercises/4/submissions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\": 2}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Il faut du code ou un lien vers un dépôt GitHub"));
    }

    @Test
    void submittingWithANonGithubLinkIs400() throws Exception {
        mvc.perform(post("/exercises/4/submissions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\": 2, \"repoUrl\": \"https://gitlab.com/bob/x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Le lien doit pointer vers GitHub"));
    }

    @Test
    void submittingCreatesTheSubmissionOnce() throws Exception {
        when(exercises.findById(4L)).thenReturn(Optional.of(exercise(LocalDate.of(2027, 1, 15), null)));
        when(students.findById(2L)).thenReturn(Optional.of(new Student(2L, "STD24002", "Bob",
                "bob@etu.kilasy.test", "+261 34 00 000 02", "L3-A")));
        when(jdbc.queryForObject(anyString(), eq(Integer.class), eq(4L), eq(2L))).thenReturn(0);
        when(jdbc.update(anyString(), any(), any(), any(), any(), any())).thenReturn(1);
        when(jdbc.queryForObject(anyString(), eq(Long.class))).thenReturn(13L);

        mvc.perform(post("/exercises/4/submissions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\": 2, \"content\": \"class A {}\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(13))
                .andExpect(jsonPath("$.late").value(false))
                .andExpect(jsonPath("$.message").value("Soumission enregistrée"));
    }

    @Test
    void submittingATimedExerciseWithoutStartIs422() throws Exception {
        when(exercises.findById(4L)).thenReturn(Optional.of(exercise(null, 30)));
        when(students.findById(2L)).thenReturn(Optional.of(new Student(2L, "STD24002", "Bob",
                "bob@etu.kilasy.test", "+261 34 00 000 02", "L3-A")));
        when(jdbc.queryForObject(anyString(), eq(Integer.class), eq(4L), eq(2L))).thenReturn(0);
        when(exercises.findStart(4L, 2L)).thenReturn(Optional.empty());

        mvc.perform(post("/exercises/4/submissions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\": 2, \"content\": \"class A {}\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value(
                        "Cet exercice est minuté : démarrez-le avec POST /exercises/4/start avant de soumettre"));
    }
}
