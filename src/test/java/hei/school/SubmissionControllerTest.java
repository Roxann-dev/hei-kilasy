package hei.school;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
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
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import hei.school.application.ExerciseRepository;
import hei.school.application.GradeNotifications;
import hei.school.application.GradePublished;
import hei.school.application.GradeSubmission;
import hei.school.application.StudentRepository;
import hei.school.application.SubmissionRecord;
import hei.school.application.SubmissionRepository;
import hei.school.application.SubmitExercise;
import hei.school.domain.Exercise;
import hei.school.domain.Student;

/** Characterization tests: they freeze the current HTTP behavior, including its oddities. */
class SubmissionControllerTest {

    private ExerciseRepository exercises;
    private SubmissionRepository submissions;
    private GradeNotifications notifications;
    private StudentRepository students;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        exercises = mock(ExerciseRepository.class);
        submissions = mock(SubmissionRepository.class);
        notifications = mock(GradeNotifications.class);
        students = mock(StudentRepository.class);
        SubmissionController controller = new SubmissionController();
        ReflectionTestUtils.setField(controller, "submissions", submissions);
        ReflectionTestUtils.setField(controller, "submitExercise",
                new SubmitExercise(exercises, students, submissions));
        ReflectionTestUtils.setField(controller, "gradeSubmission",
                new GradeSubmission(submissions, notifications));
        mvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new ApplicationExceptionHandler())
                .build();
    }

    private static SubmissionRecord submission(long id, String title, String deadline, double maxPoints,
                                               String submittedAt, String rawPoints, String feedback,
                                               String fullName) {
        Exercise exercise = new Exercise(4L, 1L, title, null, maxPoints,
                deadline == null ? null : LocalDate.parse(deadline), null);
        Student student = new Student(1L, "STD24002", fullName, "bob@etu.kilasy.test",
                "+261 34 00 000 02", "L3-A");
        return new SubmissionRecord(id, exercise, student, "public class A {}", null,
                Timestamp.valueOf(submittedAt).toLocalDateTime(), rawPoints == null ? null : new BigDecimal(rawPoints),
                feedback);
    }

    private static Exercise exercise(LocalDate deadline, Integer durationMinutes) {
        return new Exercise(4L, 1L, null, null, 20, deadline, durationMinutes);
    }

    private static Student bob() {
        return new Student(2L, "STD24002", "Bob", "bob@etu.kilasy.test", "+261 34 00 000 02", "L3-A");
    }

    @Test
    void detailOfGradedSubmissionIsNotPenalized() throws Exception {
        when(submissions.findById(1L)).thenReturn(Optional.of(submission(1, "Tri à bulles", "2026-11-10", 20,
                "2026-11-09 18:00:00", "16", "Correct", "Alice")));

        mvc.perform(get("/submissions/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grade").value(16.0))
                .andExpect(jsonPath("$.rawPoints").value(16.0))
                .andExpect(jsonPath("$.late").value(false))
                .andExpect(jsonPath("$.feedback").value("Correct"));
    }

    @Test
    void detailOfLateSubmissionUsesOneStartedDay() throws Exception {
        when(submissions.findById(2L)).thenReturn(Optional.of(submission(2, "Tri à bulles", "2026-11-10", 20,
                "2026-11-11 02:00:00", "16", "Bon travail.", "Bob")));

        mvc.perform(get("/submissions/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grade").value(14.4))
                .andExpect(jsonPath("$.late").value(true));
    }

    @Test
    void detailOfEmmaSubmissionRoundsHalfUpToThirteenPointEight() throws Exception {
        when(submissions.findById(11L)).thenReturn(Optional.of(submission(11, "Requêtes SQL avec jointures",
                "2026-11-17", 40, "2026-11-17 18:30:00", "27.5", "Attention aux jointures externes.", "Emma")));

        mvc.perform(get("/submissions/11"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grade").value(13.8))
                .andExpect(jsonPath("$.late").value(false));
    }

    @Test
    void detailOfUnknownSubmissionIs404() throws Exception {
        when(submissions.findById(99L)).thenReturn(Optional.empty());

        mvc.perform(get("/submissions/99")).andExpect(status().isNotFound());
    }

    @Test
    void gradingPublishesOneEventAndReturnsEighteen() throws Exception {
        when(submissions.findById(7L)).thenReturn(Optional.of(submission(7, "Pile et file", "2026-11-14", 10,
                "2026-11-15 08:40:00", null, null, "Bob")));

        mvc.perform(put("/submissions/7/grade")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"points\": 10, \"feedback\": \"Bien\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grade").value(18.0))
                .andExpect(jsonPath("$.rawPoints").value(10.0))
                .andExpect(jsonPath("$.maxPoints").value(10.0))
                .andExpect(jsonPath("$.late").value(true))
                .andExpect(jsonPath("$.feedback").value("Bien"));

        verify(submissions).saveGrade(7L, BigDecimal.valueOf(10.0), "Bien");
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
        when(submissions.findById(7L)).thenReturn(Optional.of(submission(7, "Pile et file", "2026-11-14", 10,
                "2026-11-15 08:40:00", null, null, "Bob")));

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
        when(students.findById(2L)).thenReturn(Optional.of(bob()));
        when(submissions.existsFor(4L, 2L)).thenReturn(false);
        when(submissions.save(anyLong(), anyLong(), anyString(), any(), any())).thenReturn(13L);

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
        when(students.findById(2L)).thenReturn(Optional.of(bob()));
        when(submissions.existsFor(4L, 2L)).thenReturn(false);
        when(exercises.findStart(4L, 2L)).thenReturn(Optional.empty());

        mvc.perform(post("/exercises/4/submissions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\": 2, \"content\": \"class A {}\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value(
                        "Cet exercice est minuté : démarrez-le avec POST /exercises/4/start avant de soumettre"));
    }

    @Test
    void submittingAnAlreadySubmittedExerciseIs409() throws Exception {
        when(exercises.findById(4L)).thenReturn(Optional.of(exercise(LocalDate.of(2027, 1, 15), null)));
        when(students.findById(2L)).thenReturn(Optional.of(bob()));
        when(submissions.existsFor(4L, 2L)).thenReturn(true);

        mvc.perform(post("/exercises/4/submissions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\": 2, \"content\": \"class A {}\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Cet étudiant a déjà soumis cet exercice"));
    }
}
