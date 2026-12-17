package hei.school;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;

import hei.school.application.GradeNotifications;
import hei.school.application.GradeSubmission;
import hei.school.application.StartExercise;
import hei.school.application.SubmitExercise;
import hei.school.infrastructure.EmailGradeNotifier;
import hei.school.infrastructure.JdbcExerciseRepository;
import hei.school.infrastructure.JdbcStudentRepository;
import hei.school.infrastructure.JdbcSubmissionRepository;
import hei.school.infrastructure.NotificationConfiguration;

/** Checks that every bean the application needs can actually be wired, without a database. */
class SpringWiringTest {

    @Test
    void contextStartsWithAllUseCasesControllersAndAdapters() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.register(ApplicationExceptionHandler.class, CsvExport.class, ExerciseController.class,
                    GradeReport.class, StudentController.class, SubmissionController.class,
                    GradeNotifications.class, SubmitExercise.class, GradeSubmission.class, StartExercise.class,
                    JdbcExerciseRepository.class, JdbcStudentRepository.class, JdbcSubmissionRepository.class,
                    EmailGradeNotifier.class, NotificationConfiguration.class);
            context.registerBean(JdbcTemplate.class, () -> mock(JdbcTemplate.class));
            context.registerBean(JavaMailSender.class, () -> mock(JavaMailSender.class));
            context.refresh();

            assertNotNull(context.getBean(SubmitExercise.class));
            assertNotNull(context.getBean(GradeSubmission.class));
            assertNotNull(context.getBean(StartExercise.class));
            assertNotNull(context.getBean(GradeNotifications.class));
            assertTrue(context.getBeansOfType(hei.school.application.GradeNotifier.class).size() == 2);
        }
    }
}
