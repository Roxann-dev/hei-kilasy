package hei.school;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import hei.school.application.ExportRow;
import hei.school.application.SubmissionRepository;
import hei.school.domain.Exercise;
import hei.school.domain.Student;

/** Characterization test for the registrar's export: separators, commas and decimals are part of the contract. */
class CsvExportTest {

    private SubmissionRepository submissions;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        submissions = mock(SubmissionRepository.class);
        CsvExport export = new CsvExport();
        ReflectionTestUtils.setField(export, "submissions", submissions);
        mvc = MockMvcBuilders.standaloneSetup(export).build();
    }

    @Test
    void exportKeepsItsHeaderColumnsCommaDecimalsAndThirteenPointEight() throws Exception {
        when(submissions.findAllForExport()).thenReturn(List.of(
                row("STD24001", "Alice", "alice@etu.kilasy.test", "L3-A", "Tri à bulles", "2026-11-10",
                        "2026-11-09 18:00:00", "16", 20),
                row("STD24005", "Emma", "emma@etu.kilasy.test", "L3-B", "Requêtes SQL avec jointures", "2026-11-17",
                        "2026-11-17 18:30:00", "27.5", 40)));

        String expected = "reference;etudiant;email;promotion;exercice;echeance;soumis_le;en_retard;note_sur_20\n"
                + "STD24001;Alice;alice@etu.kilasy.test;L3-A;Tri à bulles;2026-11-10;2026-11-09 18:00:00.0;non;16,0\n"
                + "STD24005;Emma;emma@etu.kilasy.test;L3-B;Requêtes SQL avec jointures;2026-11-17;2026-11-17 18:30:00.0;non;13,8\n";

        mvc.perform(get("/exports/grades.csv"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/csv; charset=UTF-8"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"notes-kilasy.csv\""))
                .andExpect(content().string(expected));
    }

    private static ExportRow row(String reference, String fullName, String email, String cohort,
                                 String title, String deadline, String submittedAt,
                                 String rawPoints, double maxPoints) {
        Student student = new Student(1L, reference, fullName, email, "+261 34 00 000 01", cohort);
        Exercise exercise = new Exercise(1L, 1L, title, null, maxPoints, LocalDate.parse(deadline), null);
        return new ExportRow(student, exercise, Timestamp.valueOf(submittedAt).toLocalDateTime(),
                new BigDecimal(rawPoints));
    }
}
