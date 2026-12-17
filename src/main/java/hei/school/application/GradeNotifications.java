package hei.school.application;

import java.util.List;

import org.springframework.stereotype.Service;

/**
 * Sends a published grade through every available notifier.
 * A notifier decides its own error policy: a bare notifier is critical, a tolerant one wraps another notifier.
 */
@Service
public class GradeNotifications {

    private final List<GradeNotifier> notifiers;

    public GradeNotifications(List<GradeNotifier> notifiers) {
        this.notifiers = notifiers;
    }

    public void publish(GradePublished event) {
        for (GradeNotifier notifier : notifiers) {
            notifier.send(event);
        }
    }
}
