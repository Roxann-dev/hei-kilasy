package hei.school.domain;

/** A student, without any database or web detail. */
public record Student(long id, String reference, String fullName, String email, String phone, String cohort) {
}
