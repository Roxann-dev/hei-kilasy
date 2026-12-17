package hei.school.application;

/** A business rule rejected a request. The web layer decides which status matches the kind. */
public class ApplicationException extends RuntimeException {

    private final ErrorKind kind;

    public ApplicationException(ErrorKind kind, String message) {
        super(message);
        this.kind = kind;
    }

    public ErrorKind kind() {
        return kind;
    }
}
