package hei.school;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** Characterization test for the registrar's export: separators, commas and decimals are part of the contract. */
class CsvExportTest {

    private JdbcTemplate jdbc;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        jdbc = mock(JdbcTemplate.class);
        CsvExport export = new CsvExport();
        ReflectionTestUtils.setField(export, "jdbcTemplate", jdbc);
        mvc = MockMvcBuilders.standaloneSetup(export).build();
    }

    @Test
    void exportKeepsItsHeaderColumnsCommaDecimalsAndThirteenPointEight() throws Exception {
        when(jdbc.queryForList(anyString())).thenReturn(List.of(
                row("STD24001", "Alice", "alice@etu.kilasy.test", "L3-A", "Tri à bulles", "2026-11-10",
                        "2026-11-09 18:00:00", "16", "20"),
                row("STD24005", "Emma", "emma@etu.kilasy.test", "L3-B", "Requêtes SQL avec jointures", "2026-11-17",
                        "2026-11-17 18:30:00", "27.5", "40")));

        String expected = "reference;etudiant;email;promotion;exercice;echeance;soumis_le;en_retard;note_sur_20\n"
                + "STD24001;Alice;alice@etu.kilasy.test;L3-A;Tri à bulles;2026-11-10;2026-11-09 18:00:00.0;non;16,0\n"
                + "STD24005;Emma;emma@etu.kilasy.test;L3-B;Requêtes SQL avec jointures;2026-11-17;2026-11-17 18:30:00.0;non;13,8\n";

        mvc.perform(get("/exports/grades.csv"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/csv; charset=UTF-8"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"notes-kilasy.csv\""))
                .andExpect(content().string(expected));
    }

    private static Map<String, Object> row(String reference, String fullName, String email, String cohort,
                                           String title, String deadline, String submittedAt,
                                           String rawPoints, String maxPoints) {
        Map<String, Object> row = new HashMap<>();
        row.put("reference", reference);
        row.put("full_name", fullName);
        row.put("email", email);
        row.put("cohort", cohort);
        row.put("title", title);
        row.put("deadline", Date.valueOf(deadline));
        row.put("duration_minutes", null);
        row.put("submitted_at", Timestamp.valueOf(submittedAt));
        row.put("raw_points", new BigDecimal(rawPoints));
        row.put("max_points", new BigDecimal(maxPoints));
        return row;
    }
}
