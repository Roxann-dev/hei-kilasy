package hei.school.application;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.stereotype.Service;

import hei.school.domain.GradeRules;
import hei.school.domain.SubmissionWindow;

/** Use case: a teacher grades a submission, then publishes the grade to the student. */
@Service
public class GradeSubmission {

    private final SubmissionRepository submissions;
    private final GradeNotifications notifications;

    public GradeSubmission(SubmissionRepository submissions, GradeNotifications notifications) {
        this.submissions = submissions;
        this.notifications = notifications;
    }

    public GradeResult grade(long id, BigDecimal points, String feedback) {
        if (points == null) {
            throw new ApplicationException(ErrorKind.BAD_REQUEST, "points est obligatoire");
        }
        double rawPoints = points.doubleValue();
        SubmissionRecord submission = submissions.findById(id)
                .orElseThrow(() -> new ApplicationException(ErrorKind.NOT_FOUND, "Soumission introuvable"));
        double max = submission.exercise().maxPoints();
        if (rawPoints < 0 || rawPoints > max) {
            throw new ApplicationException(ErrorKind.BAD_REQUEST, "Les points doivent être entre 0 et " + max);
        }

        submissions.saveGrade(id, points, feedback);

        SubmissionWindow window = submission.exercise().window();
        LocalDateTime submittedAt = submission.submittedAt();
        boolean late = window.isLate(submittedAt);
        double grade = GradeRules.penalizedGrade(points, BigDecimal.valueOf(max), window, submittedAt).doubleValue();

        notifications.publish(new GradePublished(submission.student().fullName(), submission.student().email(),
                submission.student().phone(), submission.exercise().title(), grade, feedback));

        return new GradeResult(id, rawPoints, max, grade, late, feedback);
    }
}
