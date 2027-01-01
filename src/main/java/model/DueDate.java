package model;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.Objects;

public record DueDate(LocalDate value) implements Comparable<DueDate> {
    public DueDate { Objects.requireNonNull(value); }

    public static DueDate parse(String raw) {
        String text = raw == null ? "" : raw.strip();
        if (text.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
            try {
                return new DueDate(LocalDate.parse(text));
            } catch (DateTimeException e) {
            }
        }
        throw new DomainException.ValidationException("Due date must be a valid date in YYYY-MM-DD format.");
    }

    public boolean isBefore(LocalDate date) { return value.isBefore(date); }

    @Override public int compareTo(DueDate other) { return value.compareTo(other.value); }
}
