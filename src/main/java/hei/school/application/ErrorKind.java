package hei.school.application;

/** What went wrong, without any HTTP or SQL detail. */
public enum ErrorKind {
    BAD_REQUEST,
    NOT_FOUND,
    CONFLICT,
    UNPROCESSABLE
}
