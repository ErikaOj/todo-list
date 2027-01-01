package model;

public record Username(String value) {
    public Username {
        value = value == null ? "" : value.strip();
        int length = value.codePointCount(0, value.length());
        if (length == 0) throw new DomainException.ValidationException("Username is required.");
    }

    public static Username of(String raw) { return new Username(raw); }
}
