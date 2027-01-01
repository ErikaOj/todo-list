package model;

import java.util.Arrays;

public final class RawPassword {
    private final char[] value;

    private RawPassword(char[] value) { this.value = value; }

    public static RawPassword of(char[] raw) {
        if (raw == null || raw.length == 0) throw new DomainException.ValidationException("Password is required.");
        if (Character.codePointCount(raw, 0, raw.length) < 8) {
            throw new DomainException.ValidationException("Password must have at least 8 characters.");
        }
        return new RawPassword(raw.clone());
    }

    public char[] chars() { return Arrays.copyOf(value, value.length); }

    @Override public String toString() { return "********"; }
}
