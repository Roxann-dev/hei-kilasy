package hei.school.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Decorator: a failure of the delegate is logged and ignored, so the grade stays published. */
public class TolerantGradeNotifier implements GradeNotifier {

    private static final Logger log = LoggerFactory.getLogger(TolerantGradeNotifier.class);

    private final GradeNotifier delegate;

    public TolerantGradeNotifier(GradeNotifier delegate) {
        this.delegate = delegate;
    }

    @Override
    public void send(GradePublished event) {
        try {
            delegate.send(event);
        } catch (RuntimeException e) {
            log.warn("Notification {} failed for {}: {}",
                    delegate.getClass().getSimpleName(), event.email(), e.getMessage());
        }
    }
}
