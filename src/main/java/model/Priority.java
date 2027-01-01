package model;

import java.util.Locale;

public enum Priority {
    LOW, MEDIUM, HIGH;

    public static Priority parse(String raw) {
        String text = raw == null ? "" : raw.strip().toUpperCase(Locale.ROOT);
        for (Priority priority : values()) {
            if (priority.name().equals(text)) return priority;
        }
        throw new DomainException.ValidationException("Priority must be LOW, MEDIUM or HIGH.");
    }
}
