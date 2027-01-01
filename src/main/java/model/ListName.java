package model;

public record ListName(String value) {
    public ListName {
        value = value == null ? "" : value.strip();
        int length = value.codePointCount(0, value.length());
        if (length < 1 || length > 40) throw new DomainException.ValidationException("List name must be 1 to 40 characters.");
    }

    public static ListName of(String raw) { return new ListName(raw); }
}
