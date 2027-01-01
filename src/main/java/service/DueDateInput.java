package service;

import java.util.Objects;

public record DueDateInput(Action action, String text) {
    public enum Action { KEEP, REMOVE, SET }

    public static DueDateInput keep() { return new DueDateInput(Action.KEEP, ""); }
    public static DueDateInput remove() { return new DueDateInput(Action.REMOVE, ""); }
    public static DueDateInput set(String text) { return new DueDateInput(Action.SET, Objects.requireNonNull(text)); }
}
