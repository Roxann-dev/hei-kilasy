package hei.school.application;

/** Outcome of grading: the data the web layer needs to build its response. */
public record GradeResult(long id, double rawPoints, double maxPoints, double grade, boolean late, String feedback) {
}
