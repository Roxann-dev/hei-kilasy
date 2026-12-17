package hei.school.infrastructure;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

import hei.school.application.GradeNotifier;
import hei.school.application.TolerantGradeNotifier;

/** Wires the SMS adapter as a tolerant notifier; the email bean stays critical by default. */
@Configuration
public class NotificationConfiguration {

    @Bean
    @Order(2)
    public GradeNotifier smsNotifier() {
        return new TolerantGradeNotifier(new SmsLogGradeNotifier());
    }
}
