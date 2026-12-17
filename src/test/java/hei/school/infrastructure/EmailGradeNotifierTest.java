package hei.school.infrastructure;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import hei.school.application.GradePublished;

/** Characterization test for the email body: dot decimal, first name, feedback, no penalty line today. */
class EmailGradeNotifierTest {

    @Test
    void emailUsesTheDotDecimalAndMentionsTheFeedback() {
        JavaMailSender mail = mock(JavaMailSender.class);
        GradePublished event = new GradePublished("Bob", "bob@etu.kilasy.test", "+261 34 00 000 02",
                "Pile et file", 18.0, "Bien");

        new EmailGradeNotifier(mail).send(event);

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail).send(captor.capture());
        SimpleMailMessage message = captor.getValue();
        assertArrayEquals(new String[]{"bob@etu.kilasy.test"}, message.getTo());
        assertEquals("notes@kilasy.test", message.getFrom());
        assertEquals("Kilasy : nouvelle note pour Pile et file", message.getSubject());
        assertTrue(message.getText().contains("Bonjour Bob,"));
        assertTrue(message.getText().contains("18.0/20."));
        assertTrue(message.getText().contains("Commentaire de l'enseignant : Bien"));
        assertTrue(message.getText().endsWith("L'équipe Kilasy"));
        assertFalse(message.getText().contains("Pénalité"));
    }

    @Test
    void emailIsACriticalNotifier() {
        assertTrue(new EmailGradeNotifier(mock(JavaMailSender.class)).isCritical());
    }
}
