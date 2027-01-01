package model;

public record TaskTitle(String value) {
    public TaskTitle {
        value = value == null ? "" : value.strip();
        int length = value.codePointCount(0, value.length());
        if (length < 1 || length > 80) throw new DomainException.ValidationException("Title must be 1 to 80 characters.");
    }

    public static TaskTitle of(String raw) { return new TaskTitle(raw); }
}
