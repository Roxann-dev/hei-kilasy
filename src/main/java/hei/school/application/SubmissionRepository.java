package hei.school.application;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Port: the submission reads and writes Kilasy actually performs. */
public interface SubmissionRepository {

    Optional<SubmissionRecord> findById(long id);

    boolean existsFor(long exerciseId, long studentId);

    long save(long exerciseId, long studentId, String content, String repoUrl, LocalDateTime submittedAt);

    void saveGrade(long id, BigDecimal rawPoints, String feedback);

    List<TranscriptRow> findForTranscript(long studentId);

    List<ExportRow> findAllForExport();
}
