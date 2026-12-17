package hei.school;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import hei.school.application.ExerciseRepository;
import hei.school.application.StartExercise;
import hei.school.application.StudentRepository;
import hei.school.domain.Exercise;
import hei.school.domain.Student;

/** Characterization tests for creation, listing and the start endpoint. */
class ExerciseControllerTest {

    private ExerciseRepository exercises;
    private StudentRepository students;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        exercises = mock(ExerciseRepository.class);
        students = mock(StudentRepository.class);
        ExerciseController controller = new ExerciseController();
        ReflectionTestUtils.setField(controller, "exercises", exercises);
        ReflectionTestUtils.setField(controller, "startExercise", new StartExercise(exercises, students));
        mvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new ApplicationExceptionHandler())
                .build();
    }

    private static Exercise exercise(LocalDate deadline, Integer durationMinutes) {
        return new Exercise(6L, 1L, "Quiz Java", null, 20, deadline, durationMinutes);
    }

    @Test
    void listReturnsExercisesWithTheirWindow() throws Exception {
        when(exercises.findAll()).thenReturn(List.of(exercise(LocalDate.of(2027, 1, 15), 30)));

        mvc.perform(get("/exercises"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Quiz Java"))
                .andExpect(jsonPath("$[0].durationMinutes").value(30));
    }

    @Test
    void detailOfUnknownExerciseIs404() throws Exception {
        when(exercises.findById(99L)).thenReturn(Optional.empty());

        mvc.perform(get("/exercises/99")).andExpect(status().isNotFound());
    }

    @Test
    void createRequiresATitle() throws Exception {
        mvc.perform(post("/exercises").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"deadline\": \"2027-01-15\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Le titre est obligatoire"));
    }

    @Test
    void createRequiresADeadlineOrADuration() throws Exception {
        mvc.perform(post("/exercises").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Quiz Java\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(
                        "Il faut une échéance (format AAAA-MM-JJ), une durée en minutes, ou les deux"));
    }

    @Test
    void createRejectsABadDeadlineFormat() throws Exception {
        mvc.perform(post("/exercises").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Quiz Java\", \"deadline\": \"15/01/2027\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("L'échéance doit être au format AAAA-MM-JJ"));
    }

    @Test
    void createStillAnswers400ForANonStringDeadline() throws Exception {
        // Today catch(Exception) turns the ClassCastException into this 400. Pinning it before narrowing the catch.
        mvc.perform(post("/exercises").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Quiz Java\", \"deadline\": 123}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("L'échéance doit être au format AAAA-MM-JJ"));
    }

    @Test
    void createRejectsAPastDeadline() throws Exception {
        mvc.perform(post("/exercises").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Quiz Java\", \"deadline\": \"2020-01-01\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("L'échéance doit être dans le futur"));
    }

    @Test
    void createRejectsANonPositiveDuration() throws Exception {
        mvc.perform(post("/exercises").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Quiz Java\", \"durationMinutes\": 0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("La durée doit être positive"));
    }

    @Test
    void createStoresTheExerciseAndReturns201() throws Exception {
        when(exercises.create(anyLong(), anyString(), any(), eq(20.0), eq(null), eq(30))).thenReturn(6L);

        mvc.perform(post("/exercises").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Quiz Java\", \"durationMinutes\": 30, \"maxPoints\": 20, \"teacherId\": 1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(6))
                .andExpect(jsonPath("$.title").value("Quiz Java"))
                .andExpect(jsonPath("$.durationMinutes").value(30));

        ArgumentCaptor<Integer> duration = ArgumentCaptor.forClass(Integer.class);
        verify(exercises).create(eq(1L), eq("Quiz Java"), eq(null), eq(20.0), eq(null), duration.capture());
        assertEquals(30, duration.getValue());
    }

    @Test
    void startingATimedExerciseReturns201Then200WithTheSameStart() throws Exception {
        LocalDateTime started = LocalDateTime.of(2026, 12, 17, 10, 0);
        when(exercises.findById(6L)).thenReturn(Optional.of(exercise(null, 30)));
        when(students.findById(1L)).thenReturn(Optional.of(new Student(1L, "STD24001", "Alice",
                "alice@etu.kilasy.test", "+261 34 00 000 01", "L3-A")));
        when(exercises.findStart(6L, 1L)).thenReturn(Optional.empty(), Optional.of(started));

        mvc.perform(post("/exercises/6/start").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\": 1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.durationMinutes").value(30))
                .andExpect(jsonPath("$.endsAt").exists());

        mvc.perform(post("/exercises/6/start").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\": 1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startedAt").value("2026-12-17T10:00:00"));
    }

    @Test
    void startingAnUntimedExerciseIs400() throws Exception {
        when(exercises.findById(6L)).thenReturn(Optional.of(exercise(LocalDate.of(2027, 1, 15), null)));

        mvc.perform(post("/exercises/6/start").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\": 1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Cet exercice n'est pas minuté"));
    }

    @Test
    void startingWithAnUnknownStudentIs404() throws Exception {
        when(exercises.findById(6L)).thenReturn(Optional.of(exercise(null, 30)));
        when(students.findById(99L)).thenReturn(Optional.empty());

        mvc.perform(post("/exercises/6/start").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\": 99}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Étudiant introuvable"));
    }
}
