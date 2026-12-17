package hei.school.application;

import java.time.LocalDateTime;

/** Outcome of a submission: the data the web layer needs to build its response. */
public record SubmitResult(long id, LocalDateTime submittedAt, boolean late) {
}
