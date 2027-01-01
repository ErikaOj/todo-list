package model;

public class DomainException extends RuntimeException {
    DomainException(String message) { super(message); }

    public static class ValidationException extends DomainException {
        public ValidationException(String message) { super(message); }
    }
    public static class UsernameTakenException extends DomainException {
        public UsernameTakenException() { super("Username is already taken."); }
    }
    public static class DuplicateListNameException extends DomainException {
        public DuplicateListNameException() { super("You already have a list with this name."); }
    }
    public static class InvalidCredentialsException extends DomainException {
        public InvalidCredentialsException() { super("Invalid username or password."); }
    }
    public static class AuthenticationRequiredException extends DomainException {
        public AuthenticationRequiredException() { super("Please log in first."); }
    }
    public static class NotFoundException extends DomainException {
        public NotFoundException() { super("Not found. / \u0645\u0648\u0631\u062f \u06cc\u0627\u0641\u062a \u0646\u0634\u062f"); }
    }
    public static class ListNotEmptyException extends DomainException {
        public ListNotEmptyException() { super("The list cannot be deleted because it still contains tasks."); }
    }
    public static class TaskNotEditableException extends DomainException {
        public TaskNotEditableException() { super("A completed task cannot be edited."); }
    }
    public static class StatusUnchangedException extends DomainException {
        public StatusUnchangedException() { super("The task already has this status."); }
    }
}
